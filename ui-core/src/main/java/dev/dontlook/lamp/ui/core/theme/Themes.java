package dev.dontlook.lamp.ui.core.theme;

import dev.dontlook.lamp.ui.core.geom.Insets;

import java.util.List;

/** Built-in themes. Colours are ARGB. */
public final class Themes {
	public static final Theme MIDNIGHT_DARK = new Theme("midnight_dark", "Midnight Dark", new ThemeTokens(
		0xFF0B0C11, // background
		0xFF141824, // surface
		0xFF1B2030, // surfaceAlt
		0xFF232A3D, // elevated
		0xFF6C8CFF, // accent
		0xFF48D6C0, // accentAlt
		0xFFE6EAF5, // textPrimary
		0xFF8A93A8, // textMuted
		0xFF2A3147, // border
		0xFF000000, // shadow
		6.0f, 10.0f, 16.0f,
		1.0f, 20.0f,
		new Insets(12.0f, 12.0f, 12.0f, 12.0f),
		8.0f,
		9.0f, 11.0f, 14.0f,
		0xC8000000
	));

	public static final Theme FROSTED_GLASS = new Theme("frosted_glass", "Frosted Glass", new ThemeTokens(
		0x99101828,
		0xCC1A2436,
		0xCC223049,
		0xDD2B3B58,
		0xFF7FD7FF,
		0xFF9B8CFF,
		0xFFF2F7FF,
		0xFFB4C2D8,
		0x665D7A9E,
		0xFF000000,
		10.0f, 16.0f, 22.0f,
		1.0f, 28.0f,
		new Insets(14.0f, 14.0f, 14.0f, 14.0f),
		10.0f,
		9.0f, 12.0f, 15.0f,
		0x8C000000
	));

	public static final Theme CLEAN_LIGHT = new Theme("clean_light", "Clean Light", new ThemeTokens(
		0xFFF3F5FA,
		0xFFFFFFFF,
		0xFFEEF1F8,
		0xFFE4E9F4,
		0xFF3B6CF6,
		0xFF12B886,
		0xFF1A1F2B,
		0xFF6B7280,
		0xFFD7DCE8,
		0xFF2A3550,
		6.0f, 10.0f, 14.0f,
		1.0f, 16.0f,
		new Insets(12.0f, 12.0f, 12.0f, 12.0f),
		8.0f,
		9.0f, 11.0f, 14.0f,
		0x33FFFFFF
	));

	private static final List<Theme> BUILT_INS = List.of(MIDNIGHT_DARK, FROSTED_GLASS, CLEAN_LIGHT);

	private Themes() {
	}

	public static List<Theme> builtIns() {
		return BUILT_INS;
	}

	public static Theme byId(String id) {
		for (Theme theme : BUILT_INS) {
			if (theme.id().equals(id)) {
				return theme;
			}
		}
		return MIDNIGHT_DARK;
	}

	public static Theme defaultTheme() {
		return MIDNIGHT_DARK;
	}
}
