package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.layout.Align;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Base for widgets with ordered children. */
public abstract class Container extends Widget {
	private final List<Widget> children = new ArrayList<>();

	protected Insets padding = Insets.ZERO;
	protected float gap;
	protected Align crossAlign = Align.START;

	protected Container(String id) {
		super(id);
	}

	public <T extends Widget> T add(T child) {
		child.attach(this);
		children.add(child);
		invalidate();
		return child;
	}

	@SafeVarargs
	public final <T extends Widget> void addAll(T... added) {
		for (T child : added) {
			add(child);
		}
	}

	public void remove(Widget child) {
		if (children.remove(child)) {
			invalidate();
		}
	}

	public List<Widget> children() {
		return Collections.unmodifiableList(children);
	}

	@SuppressWarnings("unchecked")
	protected final <T extends Container> T self() {
		return (T) this;
	}

	public <T extends Container> T padding(Insets value) {
		invalidate();
		padding = value;
		return self();
	}

	public Insets padding() {
		return padding;
	}

	public <T extends Container> T gap(float value) {
		invalidate();
		gap = Math.max(value, 0.0f);
		return self();
	}

	public float gap() {
		return gap;
	}

	public <T extends Container> T crossAlign(Align value) {
		invalidate();
		crossAlign = value;
		return self();
	}

	public Align crossAlign() {
		return crossAlign;
	}

	public Rect contentBounds() {
		return bounds.inset(padding);
	}

	@Override
	void forEachChild(java.util.function.Consumer<Widget> visitor) {
		for (Widget child : children) {
			visitor.accept(child);
		}
	}

	@Override
	public Widget hitTestDeep(float x, float y) {
		if (!hitTest(x, y)) {
			return null;
		}
		List<Widget> kids = children;
		for (int i = kids.size() - 1; i >= 0; i--) {
			Widget hit = kids.get(i).hitTestDeep(x, y);
			if (hit != null) {
				return hit;
			}
		}
		return this;
	}

	@Override
	public void applyClip(Rect clip) {
		super.applyClip(clip);
		for (Widget child : children) {
			child.applyClip(clippedBounds);
		}
	}

	@Override
	public void update(float deltaSeconds) {
		for (Widget child : children) {
			child.update(deltaSeconds);
		}
	}

	protected float totalGrow() {
		float total = 0.0f;
		for (Widget child : children) {
			total += child.grow();
		}
		return total;
	}

	protected float totalShrink() {
		float total = 0.0f;
		for (Widget child : children) {
			total += child.shrink();
		}
		return total;
	}

}
