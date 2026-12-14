package dev.dontlook.lamp.ui.core.anim;

public final class Easing {
	private Easing() {
	}

	public static float clamp01(float value) {
		return Math.clamp(value, 0.0f, 1.0f);
	}

	public static float linear(float t) {
		return clamp01(t);
	}

	public static float easeOutCubic(float t) {
		float x = 1.0f - clamp01(t);
		return 1.0f - x * x * x;
	}

	public static float easeInOutCubic(float t) {
		float x = clamp01(t);
		return x < 0.5f
			? 4.0f * x * x * x
			: 1.0f - (float) Math.pow(-2.0f * x + 2.0f, 3.0f) / 2.0f;
	}

	public static float easeOutQuint(float t) {
		float x = 1.0f - clamp01(t);
		return 1.0f - x * x * x * x * x;
	}

	public static float easeOutBack(float t) {
		float x = clamp01(t);
		float c1 = 1.70158f;
		float c3 = c1 + 1.0f;
		return 1.0f + c3 * (float) Math.pow(x - 1.0f, 3.0f) + c1 * (float) Math.pow(x - 1.0f, 2.0f);
	}

	public static float lerp(float from, float to, float t) {
		return from + (to - from) * t;
	}
}
