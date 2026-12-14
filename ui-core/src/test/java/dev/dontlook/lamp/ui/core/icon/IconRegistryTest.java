package dev.dontlook.lamp.ui.core.icon;

import dev.dontlook.lamp.ui.core.render.SpriteRegion;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.render.assets.SpriteAssetRegistry;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.widget.SpriteImage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IconRegistryTest {
	@Test
	void resolvesStableIdsWithThemeOverrideFallback() {
		IconRegistry icons = LampIcons.defaults();
		assertEquals(LampIcons.SHEET, icons.require("midnight_dark", LampIcons.CHECK).texture());

		SpriteSkin lightCheck = new SpriteSkin(
			"lamp:textures/gui/light_icons.png",
			SpriteRegion.cell(32, 32, 16, 16, 0, 0),
			null
		);
		icons.registerTheme("clean_light", LampIcons.CHECK, lightCheck);

		assertEquals(lightCheck, icons.require("clean_light", LampIcons.CHECK));
		assertEquals(LampIcons.SHEET, icons.require("frosted_glass", LampIcons.CHECK).texture());
		assertThrows(IllegalArgumentException.class, () -> icons.require(null, "missing"));
	}

	@Test
	void createsConfiguredImagesAndPublishesPacksForReloadValidation() {
		IconRegistry icons = LampIcons.defaults();
		SpriteImage image = icons.image("test.image", null, LampIcons.CROSS, 18.0f, 18.0f);
		image.measure(Constraints.loose(100.0f, 100.0f));
		assertEquals(18.0f, image.measuredSize().width(), 0.001f);
		assertEquals(18.0f, image.measuredSize().height(), 0.001f);
		IconView view = new IconView(
			"test.view", icons, LampIcons.CHECK, () -> "clean_light", 16.0f, 16.0f
		);
		assertEquals(LampIcons.CHECK, view.iconId());

		SpriteAssetRegistry assets = new SpriteAssetRegistry();
		icons.exportTo(assets);
		assertEquals(LampIcons.SHEET, assets.resolve(null, LampIcons.PANEL).orElseThrow().texture());
		assertTrue(assets.skins().size() >= 3);
	}
}
