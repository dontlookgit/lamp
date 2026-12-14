package dev.dontlook.lamp.ui.core.text;

/** One glyph quad in UI space plus its atlas UV rectangle. */
public record TextQuad(
	float x,
	float y,
	float width,
	float height,
	float u0,
	float v0,
	float u1,
	float v1,
	int logicalStart,
	int logicalEnd
) {
	public TextQuad(float x, float y, float width, float height,
					float u0, float v0, float u1, float v1) {
		this(x, y, width, height, u0, v0, u1, v1, -1, -1);
	}

	public boolean hasLogicalRange() {
		return logicalStart >= 0 && logicalEnd >= logicalStart;
	}
}
