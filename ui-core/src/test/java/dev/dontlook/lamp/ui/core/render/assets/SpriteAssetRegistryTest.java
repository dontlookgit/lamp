package dev.dontlook.lamp.ui.core.render.assets;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.render.SpriteRegion;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpriteAssetRegistryTest {
	@Test
	void themePackOverridesDefaultAndRecordsMissingKeys() {
		SpriteAssetRegistry registry = new SpriteAssetRegistry();
		SpriteSkin normal = skin(0);
		SpriteSkin dark = skin(32);
		registry.register(new SpriteAssetPack("base", null, Map.of("button", normal)));
		registry.register(new SpriteAssetPack("dark", "midnight_dark", Map.of("button", dark)));

		assertSame(dark, registry.resolve("midnight_dark", "button").orElseThrow());
		assertSame(normal, registry.resolve("clean_light", "button").orElseThrow());
		assertTrue(registry.resolve("clean_light", "missing").isEmpty());
		assertTrue(registry.diagnostics().stream().anyMatch(message -> message.contains("missing")));
		assertEquals(2L, registry.generation());
	}

	@Test
	void missingTextureValidationIsActionableAndClearable() {
		SpriteAssetRegistry registry = new SpriteAssetRegistry();
		SpriteSkin skin = skin(0);
		registry.register(new SpriteAssetPack("base", null, Map.of("button", skin)));
		registry.beginValidation();
		registry.reportMissingTexture(skin, "expected assets/lamp/textures/gui/widgets.png");
		assertTrue(registry.diagnostics().getFirst().contains("lamp:textures/gui/widgets.png"));
		registry.clearDiagnostics();
		assertTrue(registry.diagnostics().isEmpty());
	}

	private static SpriteSkin skin(int x) {
		return new SpriteSkin(
			"lamp:textures/gui/widgets.png",
			new SpriteRegion(96, 32, x, 0, 32, 32),
			Insets.all(6)
		);
	}
}
