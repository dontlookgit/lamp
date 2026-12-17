package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;

/**
 * Single-child viewport with a vertical scroll offset. Clipping is applied by
 * the renderer through {@link #contentBounds()}; the layout model keeps the
 * content's full height so the scrollbar and auditor can see it.
 */
public class ScrollContainer extends Container {
	private Widget content;
	private float scroll;
	private float contentHeight;

	public ScrollContainer(String id) {
		super(id);
		shrink(1.0f);
	}

	public <T extends Widget> T content(T child) {
		invalidate();
		if (content != null) {
			remove(content);
		}
		content = add(child);
		return child;
	}

	public Widget content() {
		return content;
	}

	public float scroll() {
		return scroll;
	}

	public float contentHeight() {
		return contentHeight;
	}

	public float maxScroll() {
		if (content == null) {
			return 0.0f;
		}
		return Math.max(0.0f, contentHeight - bounds.inset(padding).height());
	}

	public boolean scrollBy(float delta) {
		invalidate();
		if (delta == 0.0f) {
			return false;
		}
		float before = scroll;
		scroll = Math.clamp(scroll + delta, 0.0f, maxScroll());
		if (scroll != before) {
			applyScroll();
			return true;
		}
		return false;
	}

	public void scrollTo(float value) {
		invalidate();
		scroll = Math.clamp(value, 0.0f, maxScroll());
		applyScroll();
	}

	@Override
	public Size measure(Constraints constraints) {
		if (content == null) {
			return constrain(constraints, padding.horizontal(), padding.vertical());
		}

		float maxContentW = Math.max(0.0f, constraints.maxWidth() - padding.horizontal());
		Size contentSize = content.measure(new Constraints(0.0f, 0.0f, maxContentW, Constraints.UNBOUNDED));
		contentHeight = contentSize.height();

		float width = contentSize.width() + padding.horizontal();
		float height = contentSize.height() + padding.vertical();
		if (constraints.hasBoundedHeight()) {
			height = Math.min(height, constraints.maxHeight());
		}
		return constrain(constraints, width, height);
	}

	@Override
	public void arrange(Rect newBounds) {
		bounds = newBounds;
		clippedBounds = newBounds;
		if (content == null) {
			return;
		}
		scroll = Math.clamp(scroll, 0.0f, maxScroll());
		applyScroll();
	}

	private void applyScroll() {
		if (content == null) {
			return;
		}
		Rect viewport = bounds.inset(padding);
		content.arrange(new Rect(
			viewport.x(),
			viewport.y() - scroll,
			viewport.width(),
			contentHeight
		));
	}

	@Override
	public boolean onScroll(float delta) {
		invalidate();
		return scrollBy(delta * 12.0f);
	}

	@Override
	public Widget hitTestDeep(float x, float y) {
		if (!hitTest(x, y) || content == null) {
			return hitTest(x, y) ? this : null;
		}
		Widget hit = content.hitTestDeep(x, y);
		return hit != null ? hit : this;
	}

	@Override
	public void applyClip(Rect clip) {
		clippedBounds = bounds.intersect(clip);
		if (content != null) {
			content.applyClip(bounds.inset(padding).intersect(clip));
		}
	}
}
