package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.anim.Animator;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.Focusable;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Align;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.text.TextMetrics;

/** Animated header/content disclosure section. */
public final class CollapsibleSection extends Widget implements Focusable {
	private final String title;
	private final VStack content;
	private Animator expansion;
	private boolean expanded;
	private boolean focused;
	private float headerHeight = 28.0f;
	private float contentHeight;

	public CollapsibleSection(String id, String title, boolean expanded) {
		super(id);
		this.title = title == null ? "" : title;
		this.expanded = expanded;
		this.expansion = new Animator(expanded ? 1.0f : 0.0f, 0.2f, t -> {
			float x = Math.clamp((float) t, 0.0f, 1.0f);
			return 1.0f - (1.0f - x) * (1.0f - x) * (1.0f - x);
		});
		this.content = new VStack(id + ".content").crossAlign(Align.STRETCH);
		this.content.attach(this);
	}

	public String title() {
		return title;
	}

	public VStack content() {
		return content;
	}

	public <T extends Widget> T add(T child) {
		invalidate();
		return content.add(child);
	}

	@Override
	void forEachChild(java.util.function.Consumer<Widget> visitor) {
		visitor.accept(content);
	}

	public boolean expanded() {
		return expanded;
	}

	public boolean focused() {
		return focused;
	}

	public float expansion() {
		return expansion.value();
	}

	public String chevron() {
		return expanded ? "v" : ">";
	}

	public CollapsibleSection setExpanded(boolean value) {
		invalidate();
		if (expanded == value) {
			return this;
		}
		expanded = value;
		invalidate();
		expansion.animateTo(expanded ? 1.0f : 0.0f);
		return this;
	}

	public boolean toggle() {
		invalidate();
		if (!enabled()) {
			return false;
		}
		setExpanded(!expanded);
		return true;
	}

	@Override
	public boolean onKeyPressed(KeyInput event) {
		invalidate();
		if (!enabled() || event.repeat()) {
			return false;
		}
		if (event.key() == KeyInput.KEY_SPACE || event.key() == KeyInput.KEY_ENTER) {
			return toggle();
		}
		return false;
	}

	@Override
	public void onFocusGained() {
		invalidate();
		focused = true;
	}

	@Override
	public void onFocusLost() {
		invalidate();
		focused = false;
	}

	public float headerHeight() {
		return headerHeight;
	}

	public float contentHeight() {
		return contentHeight;
	}

	public Rect headerBounds() {
		return new Rect(bounds.x(), bounds.y(), bounds.width(), Math.min(headerHeight, bounds.height()));
	}

	public Rect contentBounds() {
		float visibleHeight = Math.max(0.0f, (bounds.height() - headerHeight) * expansion.value());
		return new Rect(bounds.x(), bounds.y() + headerHeight, bounds.width(), visibleHeight);
	}

	@Override
	public String displayText() {
		return title;
	}

	@Override
	public Size measure(Constraints constraints) {
		Size childSize = content.measure(new Constraints(
			0.0f, 0.0f,
			Math.max(0.0f, constraints.maxWidth()),
			Constraints.UNBOUNDED
		));
		contentHeight = childSize.height();
		float naturalHeight = headerHeight + contentHeight * expansion.value();
		float width = Math.max(
			TextMetrics.APPROXIMATE.width(title, 12.0f) + 30.0f,
			childSize.width()
		);
		return constrain(constraints, width, naturalHeight);
	}

	@Override
	public void arrange(Rect newBounds) {
		super.arrange(newBounds);
		content.measure(new Constraints(
			0.0f, 0.0f, newBounds.width(), Constraints.UNBOUNDED
		));
		contentHeight = content.measuredSize().height();
		Rect contentBounds = contentBounds();
		content.arrange(contentBounds);
		content.visible(expansion.value() > 0.001f);
	}

	@Override
	public void update(float deltaSeconds) {
		if (expansion.running()) {
			expansion.update(deltaSeconds);
			invalidate();
		}
		content.update(deltaSeconds);
	}

	@Override
	public boolean onPointerDown(PointerEvent event) {
		invalidate();
		return enabled() && event.button() == PointerButton.LEFT
			&& headerBounds().contains(event.x(), event.y());
	}

	@Override
	public boolean onPointerUp(PointerEvent event) {
		invalidate();
		if (enabled() && headerBounds().contains(event.x(), event.y())) {
			toggle();
			return true;
		}
		return false;
	}

	@Override
	public Widget hitTestDeep(float x, float y) {
		if (!visible() || !bounds.contains(x, y)) {
			return null;
		}
		if (headerBounds().contains(x, y) || !expanded) {
			return this;
		}
		Widget hit = content.hitTestDeep(x, y);
		return hit != null ? hit : this;
	}

	@Override
	public void applyClip(Rect clip) {
		clippedBounds = bounds.intersect(clip);
		content.applyClip(contentBounds().intersect(clippedBounds));
	}
}
