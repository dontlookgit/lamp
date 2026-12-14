package dev.dontlook.lamp.ui.core;

/**
 * Small, dependency-free colour helpers shared by themes, animations and the
 * headless contrast auditor.
 */
public final class ColorUtil {
	private ColorUtil() {
	}

	public static int alpha(int argb) {
		return (argb >>> 24) & 0xFF;
	}

	public static int red(int argb) {
		return (argb >>> 16) & 0xFF;
	}

	public static int green(int argb) {
		return (argb >>> 8) & 0xFF;
	}

	public static int blue(int argb) {
		return argb & 0xFF;
	}

	public static int argb(int a, int r, int g, int b) {
		return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	public static int withAlpha(int argb, int alpha) {
		return (clamp(alpha) << 24) | (argb & 0x00FFFFFF);
	}

	public static int lerpArgb(int from, int to, float t) {
		float clamped = Math.clamp(t, 0.0f, 1.0f);
		return argb(
			Math.round(alpha(from) + (alpha(to) - alpha(from)) * clamped),
			Math.round(red(from) + (red(to) - red(from)) * clamped),
			Math.round(green(from) + (green(to) - green(from)) * clamped),
			Math.round(blue(from) + (blue(to) - blue(from)) * clamped)
		);
	}

	/** WCAG relative luminance (sRGB, 0..1). */
	public static double relativeLuminance(int argb) {
		double r = linear(red(argb) / 255.0);
		double g = linear(green(argb) / 255.0);
		double b = linear(blue(argb) / 255.0);
		return 0.2126 * r + 0.7152 * g + 0.0722 * b;
	}

	/** WCAG contrast ratio, always >= 1. */
	public static double contrastRatio(int a, int b) {
		double la = relativeLuminance(a);
		double lb = relativeLuminance(b);
		double lighter = Math.max(la, lb);
		double darker = Math.min(la, lb);
		return (lighter + 0.05) / (darker + 0.05);
	}

	private static double linear(double channel) {
		return channel <= 0.04045
			? channel / 12.92
			: Math.pow((channel + 0.055) / 1.055, 2.4);
	}

	private static int clamp(int value) {
		return value < 0 ? 0 : Math.min(value, 255);
	}
}
