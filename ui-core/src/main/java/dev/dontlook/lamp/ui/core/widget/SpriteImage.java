package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;

/** Retained PNG texture or sprite-sheet region. */
public final class SpriteImage extends Widget {
	private SpriteSkin skin;
	private float preferredWidth;
	private float preferredHeight;

	public SpriteImage(String id, SpriteSkin skin) {
		super(id);
		skin(skin);
		preferredWidth = skin.region().width();
		preferredHeight = skin.region().height();
	}

	public SpriteImage skin(SpriteSkin value) {
		invalidate();
		if (value == null) {
			throw new IllegalArgumentException("SpriteImage skin must not be null");
		}
		skin = value;
		return this;
	}

	public SpriteSkin skin() {
		return skin;
	}

	public SpriteImage size(float width, float height) {
		invalidate();
		preferredWidth = Math.max(width, 0.0f);
		preferredHeight = Math.max(height, 0.0f);
		return this;
	}

	@Override
	public Size measure(Constraints constraints) {
		return constrain(constraints, preferredWidth, preferredHeight);
	}
}
