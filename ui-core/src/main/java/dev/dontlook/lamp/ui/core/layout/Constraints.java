package dev.dontlook.lamp.ui.core.layout;

import dev.dontlook.lamp.ui.core.geom.Size;

/** Min/max constraints passed down the measure pass. */
public record Constraints(float minWidth, float minHeight, float maxWidth, float maxHeight) {
	public static final float UNBOUNDED = 1_000_000.0f;

	public Constraints {
		minWidth = Math.max(minWidth, 0.0f);
		minHeight = Math.max(minHeight, 0.0f);
		maxWidth = Math.max(maxWidth, minWidth);
		maxHeight = Math.max(maxHeight, minHeight);
	}

	public static Constraints loose(float maxWidth, float maxHeight) {
		return new Constraints(0.0f, 0.0f, maxWidth, maxHeight);
	}

	public static Constraints tight(float width, float height) {
		return new Constraints(width, height, width, height);
	}

	public static Constraints unbounded() {
		return new Constraints(0.0f, 0.0f, UNBOUNDED, UNBOUNDED);
	}

	public Constraints withMax(float w, float h) {
		return new Constraints(minWidth, minHeight, w, h);
	}

	public Constraints loosen() {
		return new Constraints(0.0f, 0.0f, maxWidth, maxHeight);
	}

	public float clampWidth(float width) {
		return Math.clamp(width, minWidth, maxWidth);
	}

	public float clampHeight(float height) {
		return Math.clamp(height, minHeight, maxHeight);
	}

	public Size constrain(Size size) {
		return new Size(clampWidth(size.width()), clampHeight(size.height()));
	}

	public boolean hasBoundedWidth() {
		return maxWidth < UNBOUNDED;
	}

	public boolean hasBoundedHeight() {
		return maxHeight < UNBOUNDED;
	}
}
