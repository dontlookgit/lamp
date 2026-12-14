package dev.dontlook.lamp.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dontlook.lamp.LampClient;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** Extracts immutable geometry once and submits it through Fabric's level hooks. */
public final class LampWorldRenderer {
	private static final boolean DEMO = System.getenv("LAMP_WORLD_DEMO") != null;
	private static final boolean GLOW_DEMO = System.getenv("LAMP_GLOW_DEMO") != null;
	private static final AtomicLong FRAME = new AtomicLong();
	private static final ThreadLocal<WorldFrameSnapshot.Builder> BUILDER =
		ThreadLocal.withInitial(WorldFrameSnapshot.Builder::new);
	private static volatile WorldFrameSnapshot snapshot = WorldFrameSnapshot.empty(0L);
	private static final List<java.util.function.Consumer<WorldFrameSnapshot.Builder>> EXTRACTORS =
		new java.util.concurrent.CopyOnWriteArrayList<>();

	private LampWorldRenderer() {
	}

	public static void initialize() {
		LevelExtractionEvents.END_EXTRACTION.register(context -> {
			long frame = FRAME.incrementAndGet();
			EntityGlowManager.beginExtraction();
			WorldFrameSnapshot.Builder builder = BUILDER.get().clear().frame(frame);
			Vec3 cameraPos = context.camera().position();
			builder.camera(new WorldFrameSnapshot.Camera(
				(float) cameraPos.x, (float) cameraPos.y, (float) cameraPos.z,
				context.camera().yaw(), context.camera().xRot(), context.camera().getFov()
			));
			if (DEMO && Minecraft.getInstance().player != null) {
				addDemo(builder, cameraPos);
			}
			if (GLOW_DEMO && Minecraft.getInstance().player != null) {
				var box = Minecraft.getInstance().player.getBoundingBox();
				EntityGlowManager.set(new EntityGlowManager.Target(
					Minecraft.getInstance().player.getId(),
					(float) box.minX, (float) box.minY, (float) box.minZ,
					(float) box.maxX, (float) box.maxY, (float) box.maxZ,
					0xFF6C8CFF, true, 1.0f
				));
			}
			for (var extractor : EXTRACTORS) {
				extractor.accept(builder);
			}
			configureEntityOutlines(context);
			EntityGlowManager.extract(builder);
			WorldFrameSnapshot next = builder.build().visibleWithin(512.0f);
			var frustum = context.levelState().cameraRenderState == null
				? null
				: context.levelState().cameraRenderState.cullFrustum;
			if (frustum != null) {
				next = next.filter(primitive -> frustum.isVisible(bounds(primitive)));
			}
			snapshot = next;
		});

		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			WorldFrameSnapshot frame = snapshot;
			if (frame == null) {
				return;
			}
			submit(context.poseStack(), context.submitNodeCollector(), frame);
		});
	}

	private static void configureEntityOutlines(
		net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext context
	) {
		context.levelState().shouldShowEntityOutlines = false;
		for (EntityGlowManager.Target target : EntityGlowManager.targets()) {
			for (var state : context.levelState().entityRenderStates) {
				float x = (float) state.x;
				float y = (float) state.y;
				float z = (float) state.z;
				if (x >= target.minX() - 1.0f && x <= target.maxX() + 1.0f
					&& y >= target.minY() - 1.0f && y <= target.maxY() + 1.0f
					&& z >= target.minZ() - 1.0f && z <= target.maxZ() + 1.0f) {
					state.outlineColor = target.color();
					EntityGlowManager.markModelSilhouette(target.entityId());
					context.levelState().shouldShowEntityOutlines = true;
					break;
				}
			}
		}
	}

	public static void addExtractor(java.util.function.Consumer<WorldFrameSnapshot.Builder> extractor) {
		if (extractor != null) {
			EXTRACTORS.add(extractor);
		}
	}

	public static WorldFrameSnapshot snapshot() {
		return snapshot;
	}

	private static void submit(
		PoseStack poseStack,
		net.minecraft.client.renderer.SubmitNodeCollector collector,
		WorldFrameSnapshot frame
	) {
		List<WorldFrameSnapshot.Line> depthLines = new ArrayList<>();
		List<WorldFrameSnapshot.Line> overlayLines = new ArrayList<>();
		for (WorldFrameSnapshot.Line line : frame.lines()) {
			(line.throughWalls() ? overlayLines : depthLines).add(line);
		}
		for (WorldFrameSnapshot.Box box : frame.boxes()) {
			List<WorldFrameSnapshot.Line> target = box.throughWalls() ? overlayLines : depthLines;
			boxEdges(box, target);
			if (box.filled()) {
				collector.order(1).submitCustomGeometry(
					poseStack,
					LampWorldPipelines.quads(box.throughWalls()),
					(pose, vertices) -> filledBox(pose, vertices, box, frame.camera())
				);
			}
		}
		for (WorldFrameSnapshot.Ring ring : frame.rings()) {
			List<WorldFrameSnapshot.Line> target = ring.throughWalls() ? overlayLines : depthLines;
			ringEdges(ring, target);
		}

		if (!depthLines.isEmpty()) {
			collector.order(1).submitCustomGeometry(
				poseStack,
				LampWorldPipelines.lines(false),
				(pose, vertices) -> lines(pose, vertices, depthLines, frame.camera())
			);
		}
		if (!overlayLines.isEmpty()) {
			collector.order(1).submitCustomGeometry(
				poseStack,
				LampWorldPipelines.lines(true),
				(pose, vertices) -> lines(pose, vertices, overlayLines, frame.camera())
			);
		}
	}

	private static void lines(
		PoseStack.Pose pose,
		VertexConsumer vertices,
		List<WorldFrameSnapshot.Line> lines,
		WorldFrameSnapshot.Camera camera
	) {
		for (WorldFrameSnapshot.Line line : lines) {
			ribbon(vertices, pose, line, camera, 0.035f);
		}
	}

	private static void ribbon(
		VertexConsumer vertices,
		PoseStack.Pose pose,
		WorldFrameSnapshot.Line line,
		WorldFrameSnapshot.Camera camera,
		float halfWidth
	) {
		float dx = line.x2() - line.x1();
		float dy = line.y2() - line.y1();
		float dz = line.z2() - line.z1();
		float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (length < 0.00001f) {
			return;
		}
		dx /= length;
		dy /= length;
		dz /= length;

		float mx = (line.x1() + line.x2()) * 0.5f;
		float my = (line.y1() + line.y2()) * 0.5f;
		float mz = (line.z1() + line.z2()) * 0.5f;
		float vx = camera.x() - mx;
		float vy = camera.y() - my;
		float vz = camera.z() - mz;

		float sx = dy * vz - dz * vy;
		float sy = dz * vx - dx * vz;
		float sz = dx * vy - dy * vx;
		float sideLength = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
		if (sideLength < 0.00001f) {
			sx = 0.0f;
			sy = 1.0f;
			sz = 0.0f;
			sideLength = 1.0f;
		}
		sx = sx / sideLength * halfWidth;
		sy = sy / sideLength * halfWidth;
		sz = sz / sideLength * halfWidth;
		int color = fade(line.color(), line.distanceTo(camera));

		ribbonVertex(vertices, pose, line.x1() - sx, line.y1() - sy, line.z1() - sz,
			0.0f, -1.0f, color, halfWidth);
		ribbonVertex(vertices, pose, line.x1() + sx, line.y1() + sy, line.z1() + sz,
			0.0f, 1.0f, color, halfWidth);
		ribbonVertex(vertices, pose, line.x2() + sx, line.y2() + sy, line.z2() + sz,
			1.0f, 1.0f, color, halfWidth);
		ribbonVertex(vertices, pose, line.x2() - sx, line.y2() - sy, line.z2() - sz,
			1.0f, -1.0f, color, halfWidth);
	}

	private static void ribbonVertex(
		VertexConsumer vertices,
		PoseStack.Pose pose,
		float x, float y, float z,
		float u, float v,
		int color,
		float halfWidth
	) {
		vertices.addVertex(pose, x, y, z);
		vertices.setColor(color);
		vertices.setUv(u, v);
		vertices.setLineWidth(halfWidth);
	}

	private static void vertex(
		VertexConsumer vertices, PoseStack.Pose pose,
		float x, float y, float z, int color
	) {
		vertices.addVertex(pose, x, y, z);
		vertices.setColor(color);
		vertices.setLineWidth(2.0f);
	}

	private static void boxEdges(WorldFrameSnapshot.Box box, List<WorldFrameSnapshot.Line> out) {
		float[] xs = {box.minX(), box.maxX()};
		float[] ys = {box.minY(), box.maxY()};
		float[] zs = {box.minZ(), box.maxZ()};
		for (int x = 0; x < 2; x++) {
			for (int y = 0; y < 2; y++) {
				out.add(new WorldFrameSnapshot.Line(
					xs[x], ys[y], zs[0], xs[x], ys[y], zs[1],
					box.color(), box.throughWalls()
				));
			}
			for (int z = 0; z < 2; z++) {
				out.add(new WorldFrameSnapshot.Line(
					xs[x], ys[0], zs[z], xs[x], ys[1], zs[z],
					box.color(), box.throughWalls()
				));
			}
		}
		for (int y = 0; y < 2; y++) {
			for (int z = 0; z < 2; z++) {
				out.add(new WorldFrameSnapshot.Line(
					xs[0], ys[y], zs[z], xs[1], ys[y], zs[z],
					box.color(), box.throughWalls()
				));
			}
		}
	}

	private static void ringEdges(WorldFrameSnapshot.Ring ring, List<WorldFrameSnapshot.Line> out) {
		float previousX = pointX(ring, 0.0);
		float previousY = pointY(ring, 0.0);
		float previousZ = pointZ(ring, 0.0);
		for (int i = 1; i <= ring.segments(); i++) {
			double angle = Math.PI * 2.0 * i / ring.segments();
			float x = pointX(ring, angle);
			float y = pointY(ring, angle);
			float z = pointZ(ring, angle);
			out.add(new WorldFrameSnapshot.Line(
				previousX, previousY, previousZ, x, y, z,
				ring.color(), ring.throughWalls()
			));
			previousX = x;
			previousY = y;
			previousZ = z;
		}
	}

	private static float pointX(WorldFrameSnapshot.Ring ring, double angle) {
		float offset = (float) Math.cos(angle) * ring.radius();
		return ring.axis() == WorldFrameSnapshot.Axis.YZ ? ring.centreX() : ring.centreX() + offset;
	}

	private static float pointY(WorldFrameSnapshot.Ring ring, double angle) {
		float offset = (float) Math.sin(angle) * ring.radius();
		return switch (ring.axis()) {
			case XY, YZ -> ring.centreY() + offset;
			case XZ -> ring.centreY();
		};
	}

	private static float pointZ(WorldFrameSnapshot.Ring ring, double angle) {
		float offset = (float) Math.sin(angle) * ring.radius();
		return switch (ring.axis()) {
			case XY -> ring.centreZ();
			case XZ, YZ -> ring.centreZ() + offset;
		};
	}

	private static void filledBox(
		PoseStack.Pose pose, VertexConsumer vertices, WorldFrameSnapshot.Box box,
		WorldFrameSnapshot.Camera camera
	) {
		int color = fade(box.color(), box.distanceTo(camera));
		quad(vertices, pose, box.minX(), box.minY(), box.minZ(), box.maxX(), box.minY(), box.minZ(),
			box.maxX(), box.maxY(), box.minZ(), box.minX(), box.maxY(), box.minZ(), color);
		quad(vertices, pose, box.maxX(), box.minY(), box.maxZ(), box.minX(), box.minY(), box.maxZ(),
			box.minX(), box.maxY(), box.maxZ(), box.maxX(), box.maxY(), box.maxZ(), color);
		quad(vertices, pose, box.minX(), box.minY(), box.maxZ(), box.minX(), box.minY(), box.minZ(),
			box.minX(), box.maxY(), box.minZ(), box.minX(), box.maxY(), box.maxZ(), color);
		quad(vertices, pose, box.maxX(), box.minY(), box.minZ(), box.maxX(), box.minY(), box.maxZ(),
			box.maxX(), box.maxY(), box.maxZ(), box.maxX(), box.maxY(), box.minZ(), color);
		quad(vertices, pose, box.minX(), box.maxY(), box.minZ(), box.maxX(), box.maxY(), box.minZ(),
			box.maxX(), box.maxY(), box.maxZ(), box.minX(), box.maxY(), box.maxZ(), color);
		quad(vertices, pose, box.minX(), box.minY(), box.maxZ(), box.maxX(), box.minY(), box.maxZ(),
			box.maxX(), box.minY(), box.minZ(), box.minX(), box.minY(), box.minZ(), color);
	}

	private static void quad(
		VertexConsumer vertices, PoseStack.Pose pose,
		float x1, float y1, float z1,
		float x2, float y2, float z2,
		float x3, float y3, float z3,
		float x4, float y4, float z4,
		int color
	) {
		vertex(vertices, pose, x1, y1, z1, color);
		vertex(vertices, pose, x2, y2, z2, color);
		vertex(vertices, pose, x3, y3, z3, color);
		vertex(vertices, pose, x4, y4, z4, color);
	}

	private static int fade(int color, float distance) {
		float fade = Math.clamp(1.0f - distance / 512.0f, 0.0f, 1.0f);
		int alpha = Math.round(((color >>> 24) & 0xFF) * fade);
		return (alpha << 24) | (color & 0x00FFFFFF);
	}

	private static AABB bounds(WorldFrameSnapshot.Primitive primitive) {
		if (primitive instanceof WorldFrameSnapshot.Line line) {
			return new AABB(
				Math.min(line.x1(), line.x2()),
				Math.min(line.y1(), line.y2()),
				Math.min(line.z1(), line.z2()),
				Math.max(line.x1(), line.x2()),
				Math.max(line.y1(), line.y2()),
				Math.max(line.z1(), line.z2())
			).inflate(0.1);
		}
		if (primitive instanceof WorldFrameSnapshot.Box box) {
			return new AABB(
				box.minX(), box.minY(), box.minZ(),
				box.maxX(), box.maxY(), box.maxZ()
			).inflate(0.1);
		}
		WorldFrameSnapshot.Ring ring = (WorldFrameSnapshot.Ring) primitive;
		return new AABB(
			ring.centreX() - ring.radius(),
			ring.centreY() - ring.radius(),
			ring.centreZ() - ring.radius(),
			ring.centreX() + ring.radius(),
			ring.centreY() + ring.radius(),
			ring.centreZ() + ring.radius()
		).inflate(0.1);
	}

	private static void addDemo(WorldFrameSnapshot.Builder builder, Vec3 camera) {
		float y = (float) camera.y - 1.6f;
		builder.ring(new WorldFrameSnapshot.Ring(
			(float) camera.x, y, (float) camera.z,
			1.5f, 48, 0xCC48D6C0, false
		));
		builder.box(new WorldFrameSnapshot.Box(
			(float) camera.x - 2.0f, y, (float) camera.z - 2.0f,
			(float) camera.x - 0.5f, y + 1.5f, (float) camera.z - 0.5f,
			0xCC6C8CFF, true, false
		));
		builder.line(new WorldFrameSnapshot.Line(
			(float) camera.x, (float) camera.y, (float) camera.z,
			(float) camera.x, y, (float) camera.z,
			0xCCFFFFFF, false
		));
	}
}
