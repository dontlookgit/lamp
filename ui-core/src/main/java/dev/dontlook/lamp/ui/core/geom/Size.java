package dev.dontlook.lamp.ui.core.geom;

/** Immutable width/height pair. */
public record Size(float width, float height) {
	public static final Size ZERO = new Size(0.0f, 0.0f);

	public Size {
		width = Math.max(width, 0.0f);
		height = Math.max(height, 0.0f);
	}

	public static Size of(float width, float height) {
		return new Size(width, height);
	}

	public Size max(Size other) {
		return new Size(Math.max(width, other.width), Math.max(height, other.height));
	}

	public Size plus(float dw, float dh) {
		return new Size(width + dw, height + dh);
	}
}
