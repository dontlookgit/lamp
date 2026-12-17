package dev.dontlook.lamp.ui.core.icon;

import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.widget.Widget;

import java.util.function.Supplier;

/** A stable icon id resolved against the active theme at render time. */
public final class IconView extends Widget {
	private final IconRegistry registry;
	private final String iconId;
	private final Supplier<String> themeId;
	private float width;
	private float height;

	public IconView(
		String id,
		IconRegistry registry,
		String iconId,
		Supplier<String> themeId,
		float width,
		float height
	) {
		super(id);
		if (registry == null) {
			throw new IllegalArgumentException("Icon registry must not be null");
		}
		if (iconId == null || iconId.isBlank()) {
			throw new IllegalArgumentException("Icon id must be non-empty");
		}
		this.registry = registry;
		this.iconId = iconId;
		this.themeId = themeId == null ? () -> null : themeId;
		size(width, height);
		registry.require(this.themeId.get(), iconId);
	}

	public String iconId() {
		return iconId;
	}

	public SpriteSkin skin() {
		return registry.require(themeId.get(), iconId);
	}

	public IconView size(float width, float height) {
		invalidate();
		this.width = Math.max(0.0f, width);
		this.height = Math.max(0.0f, height);
		return this;
	}

	@Override
	public Size measure(Constraints constraints) {
		return constrain(constraints, width, height);
	}
}
