package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Align;
import dev.dontlook.lamp.ui.core.layout.Constraints;

/**
 * Floating window frame with a title bar, collapsible body and pin/resize
 * state. Content is laid out by an internal {@link VStack}.
 */
public class Window extends Widget {
	public enum ChromePart {
		NONE,
		HEADER,
		COLLAPSE,
		PIN,
		CLOSE
	}

	public enum Cursor {
		DEFAULT,
		POINTER,
		MOVE,
		TEXT
	}

	private static final float CHROME_BUTTON_SIZE = 18.0f;
	private static final float CHROME_GAP = 4.0f;
	private static final float CHROME_INSET = 5.0f;

	private final String title;
	private final VStack body;
	private Rect frame;
	private Insets padding = new Insets(8.0f, 8.0f, 8.0f, 8.0f);
	private Size minSize = new Size(140.0f, 90.0f);
	private float headerHeight = 28.0f;

	private boolean collapsed;
	private boolean pinned;
	private boolean resizable = true;
	private float expandedHeight;
	private ChromePart hoveredChrome = ChromePart.NONE;
	private ChromePart pressedChrome = ChromePart.NONE;
	private boolean closeRequested;
	private Runnable onClose;

	private long arrangedRevision = -1L;
	private boolean arrangedCacheSafe;
	private Rect arrangedBounds;
	private long clippedRevision = -1L;
	private Rect clippedWith;

	public Window(String id, String title, float width, float height) {
		super(id);
		this.title = title;
		this.frame = new Rect(0.0f, 0.0f, width, height);
		this.expandedHeight = height;
		this.body = new VStack(id + ".body");
		this.body.attach(this);
		this.body.crossAlign(Align.STRETCH);
	}

	public String title() {
		return title;
	}

	@Override
	public String displayText() {
		return title;
	}

	public VStack body() {
		return body;
	}

	public <T extends Widget> T add(T child) {
		body.add(child);
		invalidate();
		return child;
	}

	public Rect frame() {
		return frame;
	}

	public void setFrame(Rect value) {
		float width = Math.max(value.width(), minSize.width());
		float height = collapsed ? headerHeight : Math.max(value.height(), minSize.height());
		if (!collapsed) {
			expandedHeight = height;
		}
		Rect next = new Rect(value.x(), value.y(), width, height);
		if (!next.equals(frame)) {
			invalidate();
		}
		frame = next;
	}

	public Window setPosition(float x, float y) {
		invalidate();
		frame = new Rect(x, y, frame.width(), frame.height());
		return this;
	}

	public Rect headerBounds() {
		return new Rect(frame.x(), frame.y(), frame.width(), headerHeight);
	}

	public Rect collapseButtonBounds() {
		return chromeButtonBounds(2);
	}

	public Rect pinButtonBounds() {
		return chromeButtonBounds(1);
	}

	public Rect closeButtonBounds() {
		return chromeButtonBounds(0);
	}

	public Rect chromeButtonBounds(ChromePart part) {
		return switch (part) {
			case COLLAPSE -> collapseButtonBounds();
			case PIN -> pinButtonBounds();
			case CLOSE -> closeButtonBounds();
			case NONE, HEADER -> Rect.ZERO;
		};
	}

	private Rect chromeButtonBounds(int indexFromRight) {
		if (!chromeControlsFit()) {
			return Rect.ZERO;
		}
		float x = frame.right() - CHROME_INSET - CHROME_BUTTON_SIZE
			- indexFromRight * (CHROME_BUTTON_SIZE + CHROME_GAP);
		float y = frame.y() + (headerHeight - CHROME_BUTTON_SIZE) * 0.5f;
		return new Rect(x, y, CHROME_BUTTON_SIZE, CHROME_BUTTON_SIZE);
	}

	private boolean chromeControlsFit() {
		return frame.width() >= CHROME_INSET * 2.0f
			+ CHROME_BUTTON_SIZE * 3.0f
			+ CHROME_GAP * 2.0f;
	}

	public ChromePart chromeAt(float x, float y) {
		if (!visible() || !headerBounds().contains(x, y)) {
			return ChromePart.NONE;
		}
		if (closeButtonBounds().contains(x, y)) {
			return ChromePart.CLOSE;
		}
		if (pinButtonBounds().contains(x, y)) {
			return ChromePart.PIN;
		}
		if (collapseButtonBounds().contains(x, y)) {
			return ChromePart.COLLAPSE;
		}
		return ChromePart.HEADER;
	}

	public Cursor cursorAt(float x, float y) {
		return switch (chromeAt(x, y)) {
			case COLLAPSE, PIN, CLOSE -> Cursor.POINTER;
			case HEADER -> Cursor.MOVE;
			case NONE -> Cursor.DEFAULT;
		};
	}

	public ChromePart hoveredChrome() {
		return hoveredChrome;
	}

	public Window setHoveredChrome(float x, float y) {
		return setHoveredChrome(chromeAt(x, y));
	}

	public Window setHoveredChrome(ChromePart part) {
		ChromePart next = part == null ? ChromePart.NONE : part;
		if (next != hoveredChrome) {
			invalidate();
		}
		hoveredChrome = next;
		return this;
	}

	public boolean isChromeHovered(ChromePart part) {
		return hoveredChrome == part;
	}

	public Cursor requestedCursor() {
		return switch (hoveredChrome) {
			case COLLAPSE, PIN, CLOSE -> Cursor.POINTER;
			case HEADER -> Cursor.MOVE;
			case NONE -> Cursor.DEFAULT;
		};
	}

	public ChromePart pressedChrome() {
		return pressedChrome;
	}

	/**
	 * Captures a chrome button press. Header-only presses return false so the
	 * manager can continue to treat the title bar as a drag surface.
	 */
	public boolean pressChrome(float x, float y) {
		setHoveredChrome(x, y);
		ChromePart part = chromeAt(x, y);
		if (part != ChromePart.COLLAPSE && part != ChromePart.PIN && part != ChromePart.CLOSE) {
			return false;
		}
		pressedChrome = part;
		invalidate();
		return true;
	}

	public boolean releaseChrome(float x, float y) {
		ChromePart pressed = pressedChrome;
		pressedChrome = ChromePart.NONE;
		invalidate();
		setHoveredChrome(x, y);
		if (pressed == ChromePart.NONE) {
			return false;
		}
		if (chromeAt(x, y) == pressed) {
			performChromeAction(pressed);
		}
		return true;
	}

	public boolean cancelChromePress() {
		boolean hadPress = pressedChrome != ChromePart.NONE;
		pressedChrome = ChromePart.NONE;
		invalidate();
		return hadPress;
	}

	public boolean performChromeAction(ChromePart part) {
		if (part == null) {
			return false;
		}
		return switch (part) {
			case COLLAPSE -> {
				setCollapsed(!collapsed);
				yield true;
			}
			case PIN -> {
				setPinned(!pinned);
				yield true;
			}
			case CLOSE -> {
				requestClose();
				yield true;
			}
			case NONE, HEADER -> false;
		};
	}

	@Override
	public boolean onPointerDown(PointerEvent event) {
		return pressChrome(event.x(), event.y());
	}

	@Override
	public boolean onPointerUp(PointerEvent event) {
		return releaseChrome(event.x(), event.y());
	}

	public float headerHeight() {
		return headerHeight;
	}

	public Window headerHeight(float value) {
		invalidate();
		headerHeight = Math.max(12.0f, value);
		return this;
	}

	public Insets padding() {
		return padding;
	}

	public Window padding(Insets value) {
		invalidate();
		padding = value;
		return this;
	}

	public Size minSize() {
		return minSize;
	}

	public Window minSize(float width, float height) {
		invalidate();
		minSize = new Size(width, height);
		return this;
	}

	public boolean collapsed() {
		return collapsed;
	}

	public void setCollapsed(boolean value) {
		if (collapsed == value) {
			return;
		}
		collapsed = value;
		invalidate();
		if (collapsed) {
			expandedHeight = frame.height();
			frame = frame.withHeight(headerHeight);
		} else {
			frame = frame.withHeight(Math.max(expandedHeight, minSize.height()));
		}
	}

	public boolean pinned() {
		return pinned;
	}

	public Window setPinned(boolean value) {
		invalidate();
		pinned = value;
		return this;
	}

	public boolean closeRequested() {
		return closeRequested;
	}

	public Window onClose(Runnable action) {
		onClose = action;
		return this;
	}

	public void requestClose() {
		if (closeRequested) {
			return;
		}
		closeRequested = true;
		if (onClose != null) {
			onClose.run();
		}
	}

	public void clearCloseRequest() {
		closeRequested = false;
	}

	public boolean resizable() {
		return resizable;
	}

	public Window resizable(boolean value) {
		invalidate();
		resizable = value;
		return this;
	}

	public float effectiveHeight() {
		return collapsed ? headerHeight : frame.height();
	}

	public Rect contentBounds() {
		if (collapsed) {
			return Rect.ZERO;
		}
		return new Rect(
			frame.x() + padding.left(),
			frame.y() + headerHeight + padding.top(),
			frame.width() - padding.horizontal(),
			frame.height() - headerHeight - padding.vertical()
		);
	}

	@Override
	public Size measure(Constraints constraints) {
		measuredSize = new Size(frame.width(), effectiveHeight());
		return measuredSize;
	}

	/**
	 * Whether {@link #arrange(Rect)} with these bounds could change anything:
	 * false once the window was arranged with equal bounds and nothing under it
	 * invalidated since. Always true while the window holds a widget that does
	 * not report its changes (see {@link Widget#renderCacheSafe()}).
	 */
	public boolean needsArrange(Rect newBounds) {
		return !arrangedCacheSafe || arrangedRevision != revision() || !newBounds.equals(arrangedBounds);
	}

	/** Like {@link #needsArrange(Rect)} for {@link #applyClip(Rect)}. */
	public boolean needsClip(Rect clip) {
		return !arrangedCacheSafe || clippedRevision != revision() || !clip.equals(clippedWith);
	}

	/**
	 * Whether every widget in this window reports its changes through
	 * {@link Widget#invalidate()}, so the window may be drawn from cache.
	 */
	public boolean subtreeCacheSafe() {
		return cacheSafe(this);
	}

	private static boolean cacheSafe(Widget widget) {
		if (!widget.renderCacheSafe()) {
			return false;
		}
		boolean[] safe = {true};
		widget.forEachChild(child -> {
			if (safe[0] && !cacheSafe(child)) {
				safe[0] = false;
			}
		});
		return safe[0];
	}

	@Override
	void forEachChild(java.util.function.Consumer<Widget> visitor) {
		visitor.accept(body);
	}

	@Override
	public void arrange(Rect newBounds) {
		arrangeContent(newBounds);
		// Changes made while arranging belong to this layout, not to the next one.
		arrangedRevision = revision();
		arrangedBounds = newBounds;
		// The tree can only change shape through add/remove, which invalidate,
		// so this stays true until the next arrange.
		arrangedCacheSafe = subtreeCacheSafe();
	}

	private void arrangeContent(Rect newBounds) {
		bounds = newBounds;
		clippedBounds = newBounds;
		if (collapsed) {
			body.visible(false);
			body.arrange(Rect.ZERO);
			return;
		}

		Rect content = new Rect(
			newBounds.x() + padding.left(),
			newBounds.y() + headerHeight + padding.top(),
			newBounds.width() - padding.horizontal(),
			newBounds.height() - headerHeight - padding.vertical()
		);

		body.visible(true);
		body.measure(new Constraints(0.0f, 0.0f, content.width(), content.height()));
		body.arrange(content);
	}

	@Override
	public Widget hitTestDeep(float x, float y) {
		if (!visible() || !frame.contains(x, y)) {
			return null;
		}
		if (headerBounds().contains(x, y)) {
			return this;
		}
		if (collapsed) {
			return this;
		}
		Widget hit = body.hitTestDeep(x, y);
		return hit != null ? hit : this;
	}

	@Override
	public void applyClip(Rect clip) {
		clippedBounds = bounds.intersect(clip);
		if (!collapsed) {
			body.applyClip(clippedBounds.intersect(contentBounds()));
		} else {
			body.applyClip(Rect.ZERO);
		}
		clippedRevision = revision();
		clippedWith = clip;
	}

	@Override
	public void update(float deltaSeconds) {
		if (!collapsed) {
			body.update(deltaSeconds);
		}
	}
}
