package dev.dontlook.lamp.ui.core.render.assets;

import dev.dontlook.lamp.ui.core.render.SpriteSkin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Thread-safe default/theme sprite lookup with persistent diagnostics. */
public final class SpriteAssetRegistry {
	private final Map<String, SpriteAssetPack> defaultPacks = new LinkedHashMap<>();
	private final Map<String, Map<String, SpriteAssetPack>> themePacks = new LinkedHashMap<>();
	private final Set<String> missingKeys = new LinkedHashSet<>();
	private final Set<String> missingTextures = new LinkedHashSet<>();
	private long generation;

	public synchronized void register(SpriteAssetPack pack) {
		if (pack == null) {
			throw new IllegalArgumentException("Sprite pack must not be null");
		}
		if (pack.themeId() == null) {
			defaultPacks.put(pack.id(), pack);
		} else {
			themePacks.computeIfAbsent(pack.themeId(), ignored -> new LinkedHashMap<>())
				.put(pack.id(), pack);
		}
		generation++;
	}

	public synchronized void clear() {
		defaultPacks.clear();
		themePacks.clear();
		missingKeys.clear();
		missingTextures.clear();
		generation++;
	}

	public synchronized Optional<SpriteSkin> resolve(String themeId, String key) {
		SpriteSkin skin = find(themeId, key);
		if (skin == null) {
			missingKeys.add((themeId == null ? "<default>" : themeId) + ":" + key);
			return Optional.empty();
		}
		return Optional.of(skin);
	}

	public synchronized SpriteSkin resolveOr(String themeId, String key, SpriteSkin fallback) {
		SpriteSkin skin = find(themeId, key);
		if (skin == null) {
			missingKeys.add((themeId == null ? "<default>" : themeId) + ":" + key);
			return fallback;
		}
		return skin;
	}

	public synchronized Collection<SpriteSkin> skins() {
		List<SpriteSkin> result = new ArrayList<>();
		for (SpriteAssetPack pack : defaultPacks.values()) {
			result.addAll(pack.sprites().values());
		}
		for (Map<String, SpriteAssetPack> packs : themePacks.values()) {
			for (SpriteAssetPack pack : packs.values()) {
				result.addAll(pack.sprites().values());
			}
		}
		return List.copyOf(result);
	}

	public synchronized void beginValidation() {
		missingTextures.clear();
	}

	public synchronized void reportMissingTexture(SpriteSkin skin, String detail) {
		missingTextures.add(skin.texture() + ": " + detail);
	}

	public synchronized List<String> diagnostics() {
		List<String> result = new ArrayList<>();
		for (String key : missingKeys) {
			result.add("Missing sprite key " + key);
		}
		result.addAll(missingTextures);
		return List.copyOf(result);
	}

	public synchronized void clearDiagnostics() {
		missingKeys.clear();
		missingTextures.clear();
	}

	public synchronized long generation() {
		return generation;
	}

	private SpriteSkin find(String themeId, String key) {
		if (themeId != null) {
			Map<String, SpriteAssetPack> packs = themePacks.get(themeId);
			if (packs != null) {
				for (SpriteAssetPack pack : packs.values()) {
					SpriteSkin skin = pack.sprites().get(key);
					if (skin != null) {
						return skin;
					}
				}
			}
		}
		for (SpriteAssetPack pack : defaultPacks.values()) {
			SpriteSkin skin = pack.sprites().get(key);
			if (skin != null) {
				return skin;
			}
		}
		return null;
	}
}
