package dev.dontlook.lamp.ui.render;

/** Axis-aligned rounded clip shape in renderer/GUI coordinates. */
public record RoundedClip(float x, float y, float width, float height, float radius) {
	public RoundedClip {
		width = Math.max(width, 0.0f);
		height = Math.max(height, 0.0f);
		radius = Math.max(radius, 0.0f);
	}

	public boolean active() {
		return width > 0.0f && height > 0.0f;
	}

	public int packedWidthHeight() {
		int packedWidth = Math.clamp(Math.round(width * 2.0f), 0, 0x3FFF);
		int packedHeight = Math.clamp(Math.round(height * 2.0f), 0, 0x3FFF);
		return (packedWidth << 14) | packedHeight;
	}

	public int packedXY() {
		int packedX = Math.clamp(Math.round(x * 2.0f), 0, 0xFFFF);
		int packedY = Math.clamp(Math.round(y * 2.0f), 0, 0xFFFF);
		return (packedX << 16) | packedY;
	}

	public float clampedRadius() {
		return Math.min(radius, Math.min(width, height) * 0.5f);
	}

	/** CPU counterpart of the shader SDF, used for focused mask tests. */
	public float signedDistance(float px, float py) {
		float halfWidth = width * 0.5f;
		float halfHeight = height * 0.5f;
		float r = Math.min(clampedRadius(), Math.min(halfWidth, halfHeight));
		float qx = Math.abs(px - (x + halfWidth)) - halfWidth + r;
		float qy = Math.abs(py - (y + halfHeight)) - halfHeight + r;
		float outsideX = Math.max(qx, 0.0f);
		float outsideY = Math.max(qy, 0.0f);
		return Math.min(Math.max(qx, qy), 0.0f)
			+ (float) Math.sqrt(outsideX * outsideX + outsideY * outsideY)
			- r;
	}
}
