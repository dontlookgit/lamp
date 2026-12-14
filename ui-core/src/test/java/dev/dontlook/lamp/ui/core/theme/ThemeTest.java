package dev.dontlook.lamp.ui.core.theme;

import dev.dontlook.lamp.ui.core.ColorUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeTest {
	@Test
	void tokenLerpHitsBothEnds() {
		ThemeTokens from = Themes.MIDNIGHT_DARK.tokens();
		ThemeTokens to = Themes.FROSTED_GLASS.tokens();

		assertEquals(from, ThemeTokens.lerp(from, to, 0.0f));
		assertEquals(to, ThemeTokens.lerp(from, to, 1.0f));

		ThemeTokens middle = ThemeTokens.lerp(from, to, 0.5f);
		assertNotEquals(from, middle);
		assertNotEquals(to, middle);
	}

	@Test
	void themeManagerInterpolatesAndFinishes() {
		ThemeManager manager = new ThemeManager(Themes.MIDNIGHT_DARK);
		assertEquals(Themes.MIDNIGHT_DARK.tokens(), manager.tokens());
		assertFalse(manager.transitioning());

		manager.setTheme(Themes.FROSTED_GLASS);
		assertSame(Themes.FROSTED_GLASS, manager.theme());
		assertTrue(manager.transitioning());

		manager.update(0.14f);
		assertNotEquals(Themes.MIDNIGHT_DARK.tokens(), manager.tokens());
		assertNotEquals(Themes.FROSTED_GLASS.tokens(), manager.tokens());

		manager.update(1.0f);
		assertFalse(manager.transitioning());
		assertEquals(Themes.FROSTED_GLASS.tokens(), manager.tokens());
	}

	@Test
	void switchingAwayAndBackRetargets() {
		ThemeManager manager = new ThemeManager(Themes.MIDNIGHT_DARK);
		manager.setTheme(Themes.CLEAN_LIGHT);
		manager.update(0.1f);
		manager.setTheme(Themes.MIDNIGHT_DARK);
		manager.update(1.0f);
		assertEquals(Themes.MIDNIGHT_DARK.tokens(), manager.tokens());
	}

	@Test
	void builtInThemesMeetTextContrast() {
		for (Theme theme : Themes.builtIns()) {
			ThemeTokens tokens = theme.tokens();
			assertTrue(ColorUtil.contrastRatio(tokens.textPrimary(), tokens.surface()) >= 4.5,
				theme.id() + " primary text on surface");
			assertTrue(ColorUtil.contrastRatio(tokens.textPrimary(), tokens.background()) >= 4.5,
				theme.id() + " primary text on background");
			assertTrue(ColorUtil.contrastRatio(tokens.textMuted(), tokens.surface()) >= 3.0,
				theme.id() + " muted text on surface");
		}
	}

	@Test
	void unknownThemeFallsBackToDefault() {
		assertSame(Themes.MIDNIGHT_DARK, Themes.byId("does_not_exist"));
		assertEquals(3, Themes.builtIns().size());
	}
}
