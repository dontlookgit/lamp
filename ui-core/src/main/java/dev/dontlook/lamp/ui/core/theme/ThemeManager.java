package dev.dontlook.lamp.ui.core.theme;

import dev.dontlook.lamp.ui.core.anim.Easing;

/**
 * Owns the active theme and interpolates token changes. Update it with a real
 * delta in game and with a synthetic delta in the headless driver.
 */
public final class ThemeManager {
	private static final float TRANSITION_SECONDS = 0.28f;

	private Theme theme;
	private ThemeTokens from;
	private ThemeTokens target;
	private float elapsed;
	private boolean transitioning;

	public ThemeManager() {
		this(Themes.defaultTheme());
	}

	public ThemeManager(Theme initial) {
		theme = initial;
		from = initial.tokens();
		target = initial.tokens();
	}

	public Theme theme() {
		return theme;
	}

	public ThemeTokens tokens() {
		if (!transitioning) {
			return target;
		}
		float t = Easing.clamp01(elapsed / TRANSITION_SECONDS);
		return ThemeTokens.lerp(from, target, Easing.easeOutCubic(t));
	}

	public boolean transitioning() {
		return transitioning;
	}

	public void setTheme(Theme next) {
		if (next == null || next.id().equals(theme.id())) {
			return;
		}
		theme = next;
		from = tokens();
		target = next.tokens();
		elapsed = 0.0f;
		transitioning = true;
	}

	public void setTheme(String id) {
		setTheme(Themes.byId(id));
	}

	public void update(float deltaSeconds) {
		if (!transitioning) {
			return;
		}
		elapsed += Math.max(deltaSeconds, 0.0f);
		if (elapsed >= TRANSITION_SECONDS) {
			transitioning = false;
			from = target;
			elapsed = TRANSITION_SECONDS;
		}
	}

	public void snapTo(Theme next) {
		theme = next;
		from = next.tokens();
		target = next.tokens();
		transitioning = false;
		elapsed = 0.0f;
	}
}
