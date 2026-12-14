package dev.dontlook.lamp.ui.core.icon;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.render.SpriteRegion;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.render.assets.SpriteAssetPack;
import dev.dontlook.lamp.ui.core.render.assets.SpriteAssetRegistry;
import dev.dontlook.lamp.ui.core.widget.SpriteImage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Stable icon names mapped to sprite-sheet regions, with optional per-theme
 * overrides. Widgets store an icon id while rendering resolves the active skin.
 */
public final class IconRegistry {
	private final Map<String, SpriteSkin> defaultIcons = new LinkedHashMap<>();
	private final Map<String, Map<String, SpriteSkin>> themeIcons = new LinkedHashMap<>();

	public synchronized IconRegistry register(String id, SpriteSkin skin) {
		validate(id, skin);
		defaultIcons.put(id, skin);
		return this;
	}

	public synchronized IconRegistry register(String id, String texture, SpriteRegion region) {
		return register(id, new SpriteSkin(texture, region, null));
	}

	public synchronized IconRegistry registerCell(
		String id,
		String texture,
		int sheetWidth,
		int sheetHeight,
		int cellWidth,
		int cellHeight,
		int column,
		int row
	) {
		return register(id, texture, SpriteRegion.cell(
			sheetWidth, sheetHeight, cellWidth, cellHeight, column, row
		));
	}

	public synchronized IconRegistry registerTheme(String themeId, String id, SpriteSkin skin) {
		if (themeId == null || themeId.isBlank()) {
			throw new IllegalArgumentException("Icon theme id must be non-empty");
		}
		validate(id, skin);
		themeIcons.computeIfAbsent(themeId, ignored -> new LinkedHashMap<>()).put(id, skin);
		return this;
	}

	public synchronized Optional<SpriteSkin> resolve(String themeId, String id) {
		if (themeId != null) {
			Map<String, SpriteSkin> overrides = themeIcons.get(themeId);
			if (overrides != null && overrides.containsKey(id)) {
				return Optional.of(overrides.get(id));
			}
		}
		return Optional.ofNullable(defaultIcons.get(id));
	}

	public synchronized SpriteSkin require(String themeId, String id) {
		return resolve(themeId, id).orElseThrow(
			() -> new IllegalArgumentException(
				"Unknown icon '" + id + "' for theme '"
					+ (themeId == null ? "<default>" : themeId) + "'"
			)
		);
	}

	public synchronized SpriteImage image(
		String widgetId,
		String themeId,
		String iconId,
		float width,
		float height
	) {
		return new SpriteImage(widgetId, require(themeId, iconId)).size(width, height);
	}

	public synchronized List<String> ids() {
		return List.copyOf(defaultIcons.keySet());
	}

	public synchronized boolean contains(String id) {
		return defaultIcons.containsKey(id);
	}

	public synchronized void exportTo(SpriteAssetRegistry assets) {
		if (assets == null) {
			return;
		}
		assets.register(new SpriteAssetPack(
			"lamp.icons.default", null, new LinkedHashMap<>(defaultIcons)
		));
		for (Map.Entry<String, Map<String, SpriteSkin>> entry : themeIcons.entrySet()) {
			assets.register(new SpriteAssetPack(
				"lamp.icons." + entry.getKey(),
				entry.getKey(),
				new LinkedHashMap<>(entry.getValue())
			));
		}
	}

	private static void validate(String id, SpriteSkin skin) {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("Icon id must be non-empty");
		}
		if (skin == null) {
			throw new IllegalArgumentException("Icon skin must not be null");
		}
	}
}
