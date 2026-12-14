package dev.dontlook.lamp.ui.core.theme;

import dev.dontlook.lamp.ui.core.ColorUtil;
import dev.dontlook.lamp.ui.core.geom.Insets;

/** All visual tokens a widget can read. Pure data: hot-swappable and lerpable. */
public record ThemeTokens(
	int background,
	int surface,
	int surfaceAlt,
	int elevated,
	int accent,
	int accentAlt,
	int textPrimary,
	int textMuted,
	int border,
	int shadow,
	float radiusSmall,
	float radiusMedium,
	float radiusLarge,
	float borderWidth,
	float shadowBlur,
	Insets windowPadding,
	float gap,
	float fontSizeSmall,
	float fontSizeBody,
	float fontSizeTitle,
	int glassTint
) {
	public static ThemeTokens lerp(ThemeTokens a, ThemeTokens b, float t) {
		return new ThemeTokens(
			ColorUtil.lerpArgb(a.background, b.background, t),
			ColorUtil.lerpArgb(a.surface, b.surface, t),
			ColorUtil.lerpArgb(a.surfaceAlt, b.surfaceAlt, t),
			ColorUtil.lerpArgb(a.elevated, b.elevated, t),
			ColorUtil.lerpArgb(a.accent, b.accent, t),
			ColorUtil.lerpArgb(a.accentAlt, b.accentAlt, t),
			ColorUtil.lerpArgb(a.textPrimary, b.textPrimary, t),
			ColorUtil.lerpArgb(a.textMuted, b.textMuted, t),
			ColorUtil.lerpArgb(a.border, b.border, t),
			ColorUtil.lerpArgb(a.shadow, b.shadow, t),
			lerp(a.radiusSmall, b.radiusSmall, t),
			lerp(a.radiusMedium, b.radiusMedium, t),
			lerp(a.radiusLarge, b.radiusLarge, t),
			lerp(a.borderWidth, b.borderWidth, t),
			lerp(a.shadowBlur, b.shadowBlur, t),
			new Insets(
				lerp(a.windowPadding.top(), b.windowPadding.top(), t),
				lerp(a.windowPadding.right(), b.windowPadding.right(), t),
				lerp(a.windowPadding.bottom(), b.windowPadding.bottom(), t),
				lerp(a.windowPadding.left(), b.windowPadding.left(), t)
			),
			lerp(a.gap, b.gap, t),
			lerp(a.fontSizeSmall, b.fontSizeSmall, t),
			lerp(a.fontSizeBody, b.fontSizeBody, t),
			lerp(a.fontSizeTitle, b.fontSizeTitle, t),
			ColorUtil.lerpArgb(a.glassTint, b.glassTint, t)
		);
	}

	private static float lerp(float from, float to, float t) {
		return from + (to - from) * t;
	}
}
