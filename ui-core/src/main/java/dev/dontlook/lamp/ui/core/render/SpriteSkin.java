package dev.dontlook.lamp.ui.core.render;

import dev.dontlook.lamp.ui.core.geom.Insets;

/** PNG texture reference plus optional nine-slice metadata. */
public record SpriteSkin(
	String texture,
	SpriteRegion region,
	Insets slices,
	SpriteFilter filter,
	boolean integerSnap
) {
	public SpriteSkin {
		if (texture == null || texture.isBlank()) {
			throw new IllegalArgumentException("Sprite texture id must be non-empty");
		}
		if (region == null) {
			throw new IllegalArgumentException("Sprite region must not be null");
		}
		filter = filter == null ? SpriteFilter.LINEAR : filter;
	}

	public SpriteSkin(String texture, SpriteRegion region, Insets slices) {
		this(texture, region, slices, SpriteFilter.LINEAR, false);
	}

	public boolean nineSlice() {
		return slices != null;
	}

	public SpriteSkin filter(SpriteFilter value) {
		return new SpriteSkin(texture, region, slices, value, integerSnap);
	}

	public SpriteSkin integerSnap(boolean value) {
		return new SpriteSkin(texture, region, slices, filter, value);
	}
}
