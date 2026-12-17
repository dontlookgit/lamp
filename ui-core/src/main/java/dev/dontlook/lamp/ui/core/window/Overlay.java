package dev.dontlook.lamp.ui.core.window;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.widget.Widget;
import dev.dontlook.lamp.ui.core.widget.Window;

/**
 * Content rendered in a layer above every {@link Window}. Dropdown lists,
 * color pickers and tooltips share this lifecycle and hit-test behavior.
 */
public class Overlay {
	private final String id;
	private final Window owner;
	private final Widget content;

	private Rect bounds;
	private boolean open = true;
	private boolean dismissOnOutsideClick = true;
	private Runnable onClosed;

	public Overlay(String id, Window owner, Widget content, Rect bounds) {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("Overlay id must be non-empty");
		}
		if (owner == null) {
			throw new IllegalArgumentException("Overlay owner must not be null");
		}
		if (content == null) {
			throw new IllegalArgumentException("Overlay content must not be null");
		}
		this.id = id;
		this.owner = owner;
		this.content = content;
		this.bounds = bounds == null ? Rect.ZERO : bounds;
	}

	public String id() {
		return id;
	}

	public Window owner() {
		return owner;
	}

	public Widget content() {
		return content;
	}

	public Rect bounds() {
		return bounds;
	}

	public void setBounds(Rect value) {
		bounds = value == null ? Rect.ZERO : value;
	}

	public boolean open() {
		return open;
	}

	public boolean dismissOnOutsideClick() {
		return dismissOnOutsideClick;
	}

	public Overlay dismissOnOutsideClick(boolean value) {
		dismissOnOutsideClick = value;
		return this;
	}

	public Overlay onClosed(Runnable action) {
		onClosed = action;
		return this;
	}

	public boolean contains(float x, float y) {
		return open && bounds.contains(x, y);
	}

	public Widget hitTestDeep(float x, float y) {
		return contains(x, y) ? content.hitTestDeep(x, y) : null;
	}

	public void layout(Rect viewport) {
		if (!open) {
			return;
		}
		content.measure(Constraints.tight(bounds.width(), bounds.height()));
		content.arrange(bounds);
		content.applyClip(bounds.intersect(viewport));
	}

	public void update(float deltaSeconds) {
		if (open) {
			content.update(deltaSeconds);
		}
	}

	public boolean onPointerDown(PointerEvent event) {
		Widget target = hitTestDeep(event.x(), event.y());
		return target != null && target.onPointerDown(event);
	}

	public boolean onPointerDrag(PointerEvent event) {
		Widget target = hitTestDeep(event.x(), event.y());
		return target != null && target.onPointerDrag(event);
	}

	public boolean onPointerUp(PointerEvent event) {
		Widget target = hitTestDeep(event.x(), event.y());
		return target != null && target.onPointerUp(event);
	}

	public boolean scroll(PointerEvent event, float delta) {
		Widget target = hitTestDeep(event.x(), event.y());
		while (target != null) {
			if (target.onScroll(delta)) {
				return true;
			}
			target = target.parent();
		}
		return false;
	}

	public boolean keyPressed(KeyInput event) {
		return false;
	}

	public void close() {
		if (!open) {
			return;
		}
		open = false;
		owner.invalidate();
		content.visible(false);
		if (onClosed != null) {
			onClosed.run();
		}
	}
}
