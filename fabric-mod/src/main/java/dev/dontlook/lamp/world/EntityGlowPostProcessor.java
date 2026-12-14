package dev.dontlook.lamp.world;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import dev.dontlook.lamp.mixin.RenderTypeAccess;
import dev.dontlook.lamp.ui.render.LampPipelines;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderPassRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Offscreen bounding-box silhouette, two-pass blur and masked composite path.
 *
 * <p>Entity model silhouette access is not stable yet, so this uses the
 * bounding boxes supplied through {@link EntityGlowManager}. It is the P1
 * screen-space fallback and still exercises the full offscreen/blur/composite
 * architecture.</p>
 */
public final class EntityGlowPostProcessor implements AutoCloseable {
	private static final int BUFFER_BYTES = 1 << 20;
	private static final VertexFormat FORMAT = VertexFormat.builder(0)
		.addAttribute("Position", GpuFormat.RGB32_FLOAT)
		.addAttribute("Color", GpuFormat.RGBA8_UNORM)
		.addAttribute("LineWidth", GpuFormat.R32_FLOAT)
		.build();
	private static final RenderPassLayout COLOR_LAYOUT =
		RenderPassLayout.simple("lamp_glow_color", GpuFormat.RGBA8_UNORM, 1);

	private static EntityGlowPostProcessor instance;
	private static RenderPipeline silhouettePipeline;
	private static RenderPipeline compositePipeline;
	private static RenderType silhouetteType;
	private static RenderType compositeType;
	private static GpuSampler sampler;

	private final GlowRenderTarget silhouette = new GlowRenderTarget();
	private final GlowRenderTarget scratch = new GlowRenderTarget();
	private final GlowRenderTarget blurred = new GlowRenderTarget();
	private final StagedVertexBuffer vertices = new StagedVertexBuffer(
		() -> "lamp-glow-silhouette", BUFFER_BYTES
	);

	private EntityGlowPostProcessor() {
	}

	/** Parent should call once from client initialization. */
	public static void initialize() {
		if (instance != null) {
			return;
		}
		instance = new EntityGlowPostProcessor();
		LevelRenderEvents.END_MAIN.register(context -> {
			if (EntityGlowManager.enabled()) {
				instance.render(context);
			}
		});
	}

	/** Forces shader/pipeline resolution for the automated render spike. */
	public static void validatePipelines() {
		initPipelines();
		silhouetteType.prepare();
		compositeType.prepare();
		GlowBlurPass.validatePipelines();
	}

	private void render(LevelRenderPassRenderContext context) {
		initPipelines();
		var cameraState = context.levelState().cameraRenderState;
		if (cameraState == null || cameraState.pos == null || EntityGlowManager.fallbackTargets().isEmpty()) {
			return;
		}
		var mainTarget = context.gameRenderer().mainRenderTarget();
		int width = mainTarget.width;
		int height = mainTarget.height;
		if (width <= 0 || height <= 0) {
			return;
		}

		silhouette.ensureSize(width, height);
		scratch.ensureSize(width, height);
		blurred.ensureSize(width, height);

		Matrix4f viewProjection = new Matrix4f(cameraState.projectionMatrix)
			.mul(cameraState.viewRotationMatrix);
		StagedVertexBuffer.Draw draw = vertices.appendDraw(FORMAT, PrimitiveTopology.QUADS);
		VertexConsumer out = vertices.getVertexBuilder(draw);
		int emitted = 0;
		for (EntityGlowManager.Target target : EntityGlowManager.fallbackTargets()) {
			ScreenBounds bounds = projectBounds(target, viewProjection,
				(float) cameraState.pos.x, (float) cameraState.pos.y, (float) cameraState.pos.z,
				width, height);
			if (bounds == null) {
				continue;
			}
			quad(out, bounds, target.color());
			emitted++;
		}
		if (emitted == 0) {
			vertices.endDraw();
			vertices.endFrame();
			return;
		}
		vertices.endDraw();
		vertices.upload();
		StagedVertexBuffer.ExecuteInfo execute = vertices.getExecuteInfo(draw);

		CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
		try (RenderPass pass = encoder.createRenderPass(
			() -> "lamp glow silhouette",
			COLOR_LAYOUT,
			silhouette.colorView(),
			Optional.of(new Vector4f(0.0f))
		)) {
			pass.setPipeline(RenderSystem.getCompiledPipeline(
				silhouettePipeline, COLOR_LAYOUT.subpass(0)
			));
			pass.setVertexBuffer(0, execute.vertexBuffer().slice());
			pass.setIndexBuffer(execute.indexBuffer(), execute.indexType());
			pass.setViewport(0, 0, width, height);
			pass.drawIndexed(execute.indexCount(), 1, execute.firstIndex(), execute.baseVertex(), 0);
		}
		encoder.submit();
		vertices.endFrame();

		GlowBlurPass.blur(silhouette.colorView(), scratch, blurred);

		CommandEncoder compositeEncoder = RenderSystem.getDevice().createCommandEncoder();
		try (RenderPass pass = compositeEncoder.createRenderPass(
			() -> "lamp glow composite",
			COLOR_LAYOUT,
			mainTarget.getColorTextureView(),
			Optional.empty()
		)) {
			pass.setPipeline(RenderSystem.getCompiledPipeline(
				compositePipeline, COLOR_LAYOUT.subpass(0)
			));
			pass.setUniform("Sampler0", blurred.colorView(), sampler);
			pass.setUniform("Sampler1", silhouette.colorView(), sampler);
			pass.setViewport(0, 0, width, height);
			pass.draw(3, 1, 0, 0);
		}
		compositeEncoder.submit();
	}

	private static void quad(
		VertexConsumer out,
		ScreenBounds bounds,
		int color
	) {
		float left = bounds.left() * 2.0f - 1.0f;
		float right = bounds.right() * 2.0f - 1.0f;
		float top = 1.0f - bounds.top() * 2.0f;
		float bottom = 1.0f - bounds.bottom() * 2.0f;
		vertex(out, left, top, color);
		vertex(out, left, bottom, color);
		vertex(out, right, bottom, color);
		vertex(out, right, top, color);
	}

	private static void vertex(VertexConsumer out, float x, float y, int color) {
		out.addVertex(x, y, 0.0f);
		out.setColor((color & 0x00FFFFFF) | 0xFF000000);
		out.setLineWidth(0.0f);
	}

	static ScreenBounds projectBounds(
		EntityGlowManager.Target target,
		Matrix4f viewProjection,
		float cameraX,
		float cameraY,
		float cameraZ,
		int width,
		int height
	) {
		float minX = Float.POSITIVE_INFINITY;
		float minY = Float.POSITIVE_INFINITY;
		float maxX = Float.NEGATIVE_INFINITY;
		float maxY = Float.NEGATIVE_INFINITY;
		for (int i = 0; i < 8; i++) {
			float x = (i & 1) == 0 ? target.minX() : target.maxX();
			float y = (i & 2) == 0 ? target.minY() : target.maxY();
			float z = (i & 4) == 0 ? target.minZ() : target.maxZ();
			Vector4f point = new Vector4f(x - cameraX, y - cameraY, z - cameraZ, 1.0f);
			viewProjection.transform(point);
			if (point.w <= 0.0001f) {
				continue;
			}
			float nx = point.x / point.w;
			float ny = point.y / point.w;
			float sx = (nx * 0.5f + 0.5f) * width;
			float sy = (0.5f - ny * 0.5f) * height;
			minX = Math.min(minX, sx);
			minY = Math.min(minY, sy);
			maxX = Math.max(maxX, sx);
			maxY = Math.max(maxY, sy);
		}
		if (!Float.isFinite(minX) || maxX <= minX || maxY <= minY) {
			return null;
		}
		return new ScreenBounds(
			Math.clamp(minX / width, 0.0f, 1.0f),
			Math.clamp(minY / height, 0.0f, 1.0f),
			Math.clamp(maxX / width, 0.0f, 1.0f),
			Math.clamp(maxY / height, 0.0f, 1.0f)
		);
	}

	record ScreenBounds(float left, float top, float right, float bottom) {
	}

	private static void initPipelines() {
		if (silhouettePipeline != null) {
			return;
		}
		silhouettePipeline = RenderPipeline.builder()
			.withLocation(LampPipelines.id("pipeline/glow_silhouette"))
			.withVertexShader(LampPipelines.id("core/glow_silhouette"))
			.withFragmentShader(LampPipelines.id("core/glow_silhouette"))
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withPrimitiveTopology(PrimitiveTopology.QUADS)
			.withVertexBinding(0, FORMAT)
			.withCull(false)
			.build();
		compositePipeline = RenderPipeline.builder()
			.withLocation(LampPipelines.id("pipeline/glow_composite"))
			.withVertexShader(LampPipelines.id("core/glow_composite"))
			.withFragmentShader(LampPipelines.id("core/glow_composite"))
			.withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
			.withCull(false)
			.build();
		silhouetteType = RenderTypeAccess.lamp$create(
			"lamp:glow_silhouette",
			RenderSetup.nonOitBuilder(silhouettePipeline).createRenderSetup()
		);
		compositeType = RenderTypeAccess.lamp$create(
			"lamp:glow_composite",
			RenderSetup.nonOitBuilder(compositePipeline).createRenderSetup()
		);
		GpuDevice device = RenderSystem.getDevice();
		sampler = device.createSampler(
			AddressMode.CLAMP_TO_EDGE,
			AddressMode.CLAMP_TO_EDGE,
			FilterMode.LINEAR,
			FilterMode.LINEAR,
			1,
			OptionalDouble.empty()
		);
	}

	@Override
	public void close() {
		silhouette.close();
		scratch.close();
		blurred.close();
		vertices.close();
	}
}
