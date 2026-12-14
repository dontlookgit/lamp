package dev.dontlook.lamp.world.demo;

/** Deterministic isometric projection used by the automated world demo. */
public final class WorldDemoProjection {
	public record Point(float x, float y, float depth) {
	}

	private final float centreX;
	private final float horizonY;
	private final float scale;

	public WorldDemoProjection(float width, float height) {
		centreX = width * 0.58f;
		horizonY = height * 0.46f;
		scale = Math.max(8.0f, Math.min(width, height) / 14.0f);
	}

	public Point project(float x, float y, float z) {
		return new Point(
			centreX + (x - z) * scale,
			horizonY + (x + z) * scale * 0.42f - y * scale,
			x + z - y * 0.25f
		);
	}
}
