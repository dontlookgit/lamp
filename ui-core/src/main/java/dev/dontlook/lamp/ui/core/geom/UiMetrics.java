package dev.dontlook.lamp.ui.core.geom;

/**
 * Maps Minecraft's GUI units to Lamp's logical UI units.
 *
 * <p>Vanilla GUI scale is still applied by the game; Lamp adds an independent
 * user multiplier so the layout can stay at desktop-like densities (e.g. 1.25x)
 * while the shaders receive physical pixel sizes for anti-aliasing.</p>
 */
public record UiMetrics(float guiWidth, float guiHeight, float guiScale, float userScale) {
	public UiMetrics {
		guiWidth = Math.max(guiWidth, 1.0f);
		guiHeight = Math.max(guiHeight, 1.0f);
		guiScale = Math.clamp(guiScale, 0.5f, 8.0f);
		userScale = Math.clamp(userScale, 0.5f, 4.0f);
	}

	public static UiMetrics of(float guiWidth, float guiHeight, float guiScale, float userScale) {
		return new UiMetrics(guiWidth, guiHeight, guiScale, userScale);
	}

	public float logicalWidth() {
		return guiWidth / userScale;
	}

	public float logicalHeight() {
		return guiHeight / userScale;
	}

	/** Logical UI units -> physical pixels, for MSDF pixel ranges and hairlines. */
	public float physicalScale() {
		return guiScale * userScale;
	}

	public float toGui(float logicalUnits) {
		return logicalUnits * userScale;
	}

	public float toLogical(float guiUnits) {
		return guiUnits / userScale;
	}

	public Rect logicalViewport() {
		return new Rect(0.0f, 0.0f, logicalWidth(), logicalHeight());
	}
}
