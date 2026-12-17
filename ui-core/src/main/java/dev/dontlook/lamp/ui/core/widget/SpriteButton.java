package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.render.SpriteButtonSkins;

/** Button whose background is supplied by a PNG sprite-sheet region. */
public final class SpriteButton extends Button {
	private SpriteButtonSkins skins;
	private boolean selected;

	public SpriteButton(String id, String text, SpriteSkin skin) {
		super(id, text);
		skins(new SpriteButtonSkins(skin));
	}

	public SpriteButton skin(SpriteSkin value) {
		invalidate();
		return skins(new SpriteButtonSkins(value));
	}

	public SpriteButton skins(SpriteButtonSkins value) {
		invalidate();
		if (value == null) {
			throw new IllegalArgumentException("SpriteButton skins must not be null");
		}
		skins = value;
		return this;
	}

	public SpriteSkin skin() {
		return skins.resolve(hovered(), pressed(), !enabled(), selected);
	}

	public SpriteButtonSkins skins() {
		return skins;
	}

	public boolean selected() {
		return selected;
	}

	public SpriteButton selected(boolean value) {
		invalidate();
		selected = value;
		return this;
	}
}
