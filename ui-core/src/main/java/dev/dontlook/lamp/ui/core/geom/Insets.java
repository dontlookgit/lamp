package dev.dontlook.lamp.ui.core.geom;

/** Immutable edge insets. */
public record Insets(float top, float right, float bottom, float left) {
	public static final Insets ZERO = new Insets(0.0f, 0.0f, 0.0f, 0.0f);

	public Insets {
		top = Math.max(top, 0.0f);
		right = Math.max(right, 0.0f);
		bottom = Math.max(bottom, 0.0f);
		left = Math.max(left, 0.0f);
	}

	public static Insets all(float value) {
		return new Insets(value, value, value, value);
	}

	public static Insets symmetric(float horizontal, float vertical) {
		return new Insets(vertical, horizontal, vertical, horizontal);
	}

	public static Insets horizontal(float value) {
		return new Insets(0.0f, value, 0.0f, value);
	}

	public static Insets vertical(float value) {
		return new Insets(value, 0.0f, value, 0.0f);
	}

	public static Insets of(float top, float right, float bottom, float left) {
		return new Insets(top, right, bottom, left);
	}

	public float horizontal() {
		return left + right;
	}

	public float vertical() {
		return top + bottom;
	}

	public Insets plus(Insets other) {
		return new Insets(
			top + other.top,
			right + other.right,
			bottom + other.bottom,
			left + other.left
		);
	}
}
