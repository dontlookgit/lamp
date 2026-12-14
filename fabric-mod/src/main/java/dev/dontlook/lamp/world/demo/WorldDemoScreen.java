package dev.dontlook.lamp.world.demo;

import dev.dontlook.lamp.ui.core.ColorUtil;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.text.TextAlign;
import dev.dontlook.lamp.ui.render.UiRenderer;
import dev.dontlook.lamp.world.WorldFrameSnapshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Automated visual demo for world boxes, tracers, rings and ESP depth mode. */
public final class WorldDemoScreen extends Screen {
	private static final int TEXT = 0xFFF2F5FF;
	private static final int MUTED = 0xFFAAB5CB;
	private static final int ACCENT = 0xFF6C8CFF;
	private static final int ACCENT_2 = 0xFF48D6C0;

	private boolean throughWalls = true;
	private Rect toggleBounds = Rect.ZERO;

	public WorldDemoScreen() {
		super(Component.literal("Lamp world demo"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		UiRenderer.beginFrame();
		UiRenderer ui = new UiRenderer(graphics);
		drawBackdrop(ui);

		WorldDemoProjection projection = new WorldDemoProjection(ui.width(), ui.height());
		drawGrid(ui, projection);
		for (WorldFrameSnapshot.Line tracer : WorldDemoScene.tracers(throughWalls)) {
			drawLine(ui, projection, tracer, throughWalls ? 2.4f : 1.7f);
		}
		for (WorldFrameSnapshot.Ring ring : WorldDemoScene.rings()) {
			drawRing(ui, projection, ring);
		}
		for (WorldFrameSnapshot.Box box : WorldDemoScene.boxes()) {
			for (WorldFrameSnapshot.Line edge : WorldDemoScene.boxEdges(box)) {
				drawLine(ui, projection, edge, 1.6f);
			}
			drawBoxFace(ui, projection, box);
		}

		drawCard(ui);
		UiRenderer.endFrame();
	}

	private void drawCard(UiRenderer ui) {
		int width = Math.min(280, ui.width() - 32);
		int x = 16;
		int y = 16;
		ui.rect(x, y, width, 92, 12.0f,
			0xEB171C29, 0xE60F131D, 1.0f, 0xFF36405D,
			14.0f, 8.0f, 0x88000000);
		ui.textMsdfWithShadow("World renderer", x + 14, y + 10, 19.0f, TEXT,
			0xB0000000, 1.5f, 2.0f);
		ui.textMsdf("Boxes, tracers and rings", x + 14, y + 39, 11.0f, MUTED);

		toggleBounds = Rect.of(x + 14, y + 59, width - 28, 23);
		int fillTop = throughWalls ? ACCENT : 0xFF242B3A;
		int fillBottom = throughWalls ? ColorUtil.lerpArgb(ACCENT, 0xFF1C2333, 0.3f) : 0xFF181D29;
		ui.rect(toggleBounds.x(), toggleBounds.y(), toggleBounds.width(), toggleBounds.height(),
			7.0f, fillTop, fillBottom, 1.0f, throughWalls ? 0xFFA7B7FF : 0xFF3A4562,
			throughWalls ? 6.0f : 0.0f, 1.0f,
			throughWalls ? 0x884859C8 : 0);
		float lineHeight = dev.dontlook.lamp.ui.core.text.TextMetrics.APPROXIMATE.lineHeight(11.0f);
		ui.textMsdf(
			"ESP through walls: " + (throughWalls ? "ON" : "OFF"),
			toggleBounds.x(), toggleBounds.y() + (toggleBounds.height() - lineHeight) * 0.5f,
			11.0f, 0xFFFFFFFF, toggleBounds.width(), 1, TextAlign.CENTER, false
		);
	}

	private static void drawBackdrop(UiRenderer ui) {
		ui.rect(0, 0, ui.width(), ui.height(), 0.0f,
			0xFF101827, 0xFF0B0F18, 0.0f, 0, 0.0f, 0.0f, 0);
		int horizon = Math.round(ui.height() * 0.46f);
		ui.rect(0, horizon, ui.width(), ui.height() - horizon, 0.0f,
			0xFF16241D, 0xFF090E0B, 0.0f, 0, 0.0f, 0.0f, 0);
		ui.rect(0, horizon - 36, ui.width(), 36, 0.0f,
			0x0018273A, 0xFF17231C, 0.0f, 0, 0.0f, 0.0f, 0);
	}

	private static void drawGrid(UiRenderer ui, WorldDemoProjection projection) {
		for (int i = -6; i <= 6; i++) {
			WorldDemoProjection.Point a = projection.project(i, 0, -6);
			WorldDemoProjection.Point b = projection.project(i, 0, 6);
			drawProjectedLine(ui, a, b, 0x304C6682, 1.0f);
			WorldDemoProjection.Point c = projection.project(-6, 0, i);
			WorldDemoProjection.Point d = projection.project(6, 0, i);
			drawProjectedLine(ui, c, d, 0x304C6682, 1.0f);
		}
	}

	private static void drawRing(
		UiRenderer ui, WorldDemoProjection projection, WorldFrameSnapshot.Ring ring
	) {
		float previousX = pointX(ring, 0.0);
		float previousY = pointY(ring, 0.0);
		float previousZ = pointZ(ring, 0.0);
		WorldDemoProjection.Point previous = projection.project(previousX, previousY, previousZ);
		for (int i = 1; i <= ring.segments(); i++) {
			double angle = Math.PI * 2.0 * i / ring.segments();
			WorldDemoProjection.Point next = projection.project(
				pointX(ring, angle), pointY(ring, angle), pointZ(ring, angle)
			);
			drawProjectedLine(ui, previous, next, ring.color(), 1.5f);
			previous = next;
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

	private static void drawBoxFace(
		UiRenderer ui, WorldDemoProjection projection, WorldFrameSnapshot.Box box
	) {
		sample(ui, projection, box, box.minX(), box.maxY(), box.minZ(),
			box.maxX(), box.maxY(), box.minZ(), 0x50343C54);
	}

	private static void sample(
		UiRenderer ui, WorldDemoProjection projection,
		WorldFrameSnapshot.Box box,
		float ax, float ay, float az,
		float bx, float by, float bz,
		int color
	) {
		int sections = 8;
		for (int x = 0; x < sections; x++) {
			for (int y = 0; y < sections; y++) {
				float u = (x + 0.5f) / sections;
				float v = (y + 0.5f) / sections;
				WorldDemoProjection.Point point = projection.project(
					ax + (bx - ax) * u,
					ay + (by - ay) * v,
					az + (bz - az) * u
				);
				ui.rect(point.x() - 3.0f, point.y() - 3.0f, 6.0f, 6.0f, 1.0f,
					ColorUtil.withAlpha(color, 0x24), ColorUtil.withAlpha(color, 0x24),
					0.0f, 0, 0.0f, 0.0f, 0);
			}
		}
	}

	private static void drawLine(
		UiRenderer ui, WorldDemoProjection projection,
		WorldFrameSnapshot.Line line, float thickness
	) {
		drawProjectedLine(
			ui,
			projection.project(line.x1(), line.y1(), line.z1()),
			projection.project(line.x2(), line.y2(), line.z2()),
			line.color(),
			thickness
		);
	}

	private static void drawProjectedLine(
		UiRenderer ui,
		WorldDemoProjection.Point from,
		WorldDemoProjection.Point to,
		int color,
		float thickness
	) {
		float dx = to.x() - from.x();
		float dy = to.y() - from.y();
		int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / 2.0f));
		for (int i = 0; i <= steps; i++) {
			float t = (float) i / steps;
			float x = from.x() + dx * t;
			float y = from.y() + dy * t;
			ui.rect(x - thickness * 0.5f, y - thickness * 0.5f, thickness, thickness,
				thickness * 0.5f, color, color, 0.0f, 0, 0.0f, 0.0f, 0);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isLeftMouse() && toggleBounds.contains((float) event.x(), (float) event.y())) {
			throughWalls = !throughWalls;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}
}
