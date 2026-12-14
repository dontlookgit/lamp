package dev.dontlook.lamp.ui.core.icon;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.render.SpriteRegion;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;

/** Built-in icon ids backed by the bundled 96x32 widget sprite sheet. */
public final class LampIcons {
	public static final String SHEET = "lamp:textures/gui/widgets.png";
	public static final String PANEL = "panel";
	public static final String CHECK = "check";
	public static final String CROSS = "cross";

	private LampIcons() {
	}

	public static IconRegistry defaults() {
		return new IconRegistry()
			.register(PANEL, new SpriteSkin(
				SHEET, SpriteRegion.cell(96, 32, 32, 32, 0, 0), Insets.all(6.0f)
			))
			.registerCell(CHECK, SHEET, 96, 32, 32, 32, 2, 0)
			.registerCell(CROSS, SHEET, 96, 32, 32, 32, 1, 0);
	}
}
