package dev.dontlook.lamp.ui.core.render.assets;

import dev.dontlook.lamp.ui.core.render.SpriteSkin;

import java.util.LinkedHashMap;
import java.util.Map;

/** Named sprite set, optionally scoped to a theme. */
public record SpriteAssetPack(String id, String themeId, Map<String, SpriteSkin> sprites) {
	public SpriteAssetPack {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("Sprite pack id must be non-empty");
		}
		themeId = themeId == null || themeId.isBlank() ? null : themeId;
		Map<String, SpriteSkin> copy = new LinkedHashMap<>();
		if (sprites != null) {
			for (Map.Entry<String, SpriteSkin> entry : sprites.entrySet()) {
				if (entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null) {
					throw new IllegalArgumentException("Sprite pack keys and skins must be non-empty");
				}
				copy.put(entry.getKey(), entry.getValue());
			}
		}
		sprites = Map.copyOf(copy);
	}
}
