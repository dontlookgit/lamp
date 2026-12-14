package dev.dontlook.lamp.ui.core.render;

/** Optional per-state PNG skins with normal-state fallback. */
public record SpriteButtonSkins(
	SpriteSkin normal,
	SpriteSkin hover,
	SpriteSkin pressed,
	SpriteSkin disabled,
	SpriteSkin selected
) {
	public SpriteButtonSkins {
		if (normal == null) {
			throw new IllegalArgumentException("SpriteButton normal skin is required");
		}
	}

	public SpriteButtonSkins(SpriteSkin normal) {
		this(normal, normal, normal, normal, normal);
	}

	public SpriteSkin resolve(
		boolean hovered,
		boolean pressed,
		boolean disabledState,
		boolean selectedState
	) {
		if (disabledState) {
			return this.disabled == null ? normal : this.disabled;
		}
		if (selectedState) {
			return this.selected == null ? normal : this.selected;
		}
		if (pressed) {
			return this.pressed == null ? normal : this.pressed;
		}
		if (hovered) {
			return this.hover == null ? normal : this.hover;
		}
		return normal;
	}
}
