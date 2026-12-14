package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.config.WindowState;
import dev.dontlook.lamp.ui.core.geom.Rect;

/** Persistable floating panel using the regular window drag/layout machinery. */
public final class PopupPanel extends Window {
	public PopupPanel(String id, String title, float width, float height) {
		super(id, title, width, height);
	}

	public PopupPanel(String id, String title, WindowState state) {
		this(id, title, state.width(), state.height());
		apply(state);
	}

	public PopupPanel apply(WindowState state) {
		if (state == null) {
			return this;
		}
		setPinned(state.pinned());
		setCollapsed(state.collapsed());
		setFrame(new Rect(state.x(), state.y(), state.width(), state.height()));
		return this;
	}

	public WindowState state() {
		return new WindowState(
			id(), frame().x(), frame().y(), frame().width(), frame().height(),
			collapsed(), pinned()
		);
	}

	public PopupPanel clampTo(Rect viewport) {
		if (viewport == null || viewport.isEmpty()) {
			return this;
		}
		float width = Math.min(frame().width(), viewport.width());
		float height = Math.min(effectiveHeight(), viewport.height());
		float x = Math.clamp(frame().x(), viewport.x(), viewport.right() - width);
		float y = Math.clamp(frame().y(), viewport.y(), viewport.bottom() - height);
		if (collapsed()) {
			setPosition(x, y);
		} else {
			setFrame(new Rect(x, y, width, height));
		}
		return this;
	}
}
