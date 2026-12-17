package dev.dontlook.lamp.ui.core.input;

import dev.dontlook.lamp.ui.core.accessibility.AccessibilityBus;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.widget.Container;
import dev.dontlook.lamp.ui.core.widget.Widget;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.Overlay;
import dev.dontlook.lamp.ui.core.window.WindowManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.LongSupplier;

/**
 * Routes pointer/keyboard events through the window Z-stack and the focus
 * stack. A pointer-down that lands on a widget captures that widget until the
 * button is released, so sliders keep tracking outside their bounds.
 */
public final class UiInputRouter {
	private static final long DOUBLE_CLICK_NANOS = 300_000_000L;
	private static final float DOUBLE_CLICK_DISTANCE = 4.0f;

	private final WindowManager windows;
	private final FocusStack focus;
	private final LongSupplier nanoClock;

	private Widget pressed;
	private Window pressedWindow;
	private boolean overlayPressed;
	private Widget lastClickTarget;
	private long lastClickNanos;
	private float lastClickX;
	private float lastClickY;
	private boolean hasLastClick;

	public UiInputRouter(WindowManager windows, FocusStack focus) {
		this(windows, focus, System::nanoTime);
	}

	/**
	 * Uses a supplied monotonic nanosecond clock. Tests use this overload to
	 * exercise double-click timing without wall-clock sleeps.
	 */
	public UiInputRouter(WindowManager windows, FocusStack focus, LongSupplier nanoClock) {
		this.windows = windows;
		this.focus = focus;
		this.nanoClock = nanoClock;
	}

	public FocusStack focus() {
		return focus;
	}

	public AccessibilityBus accessibility() {
		return focus.accessibility();
	}

	public Widget pressedWidget() {
		return pressed;
	}

	public Window pressedWindow() {
		return pressedWindow;
	}

	public boolean mousePressed(PointerEvent event) {
		invalidateWindows();
		Overlay overlay = windows.topOverlayAt(event.x(), event.y());
		if (overlay != null) {
			return pressOverlay(overlay, event);
		}
		if (windows.hasOverlays()) {
			Overlay top = windows.topOverlay();
			if (top != null && top.dismissOnOutsideClick()) {
				windows.removeOverlay(top);
			}
			pressed = null;
			pressedWindow = top == null ? null : top.owner();
			overlayPressed = true;
			focus.clear();
			clearClickSequence();
			return true;
		}

		overlayPressed = false;
		Window window = windows.topAt(event.x(), event.y());
		if (window == null) {
			pressed = null;
			pressedWindow = null;
			overlayPressed = false;
			focus.clear();
			return false;
		}

		boolean windowCaptured = windows.beginInteraction(window, event.x(), event.y());
		Widget target = window.hitTestDeep(event.x(), event.y());

		pressedWindow = window;
		pressed = null;

		if (windowCaptured) {
			return true;
		}
		if (target == null || target == window) {
			focus.clear();
			clearClickSequence();
			return true;
		}

		long now = nanoClock.getAsLong();
		if (isDoubleClick(target, event, now) && target.onDoubleClick(event)) {
			pressed = null;
			if (target instanceof Focusable focusable) {
				focus.request(focusable);
			} else {
				focus.clear();
			}
			clearClickSequence();
			return true;
		}

		boolean consumed = target.onPointerDown(event);
		pressed = consumed ? target : null;

		if (consumed && target instanceof Focusable focusable) {
			focus.request(focusable);
		} else {
			focus.clear();
		}

		if (consumed && event.button() == PointerButton.LEFT) {
			lastClickTarget = target;
			lastClickNanos = now;
			lastClickX = event.x();
			lastClickY = event.y();
			hasLastClick = true;
		} else {
			clearClickSequence();
		}

		return consumed || target != null;
	}

	private boolean pressOverlay(Overlay overlay, PointerEvent event) {
		Widget target = overlay.hitTestDeep(event.x(), event.y());
		pressedWindow = overlay.owner();
		overlayPressed = true;
		pressed = null;
		if (target == null) {
			focus.clear();
			return true;
		}

		long now = nanoClock.getAsLong();
		if (isDoubleClick(target, event, now) && target.onDoubleClick(event)) {
			if (target instanceof Focusable focusable) {
				focus.request(focusable);
			}
			clearClickSequence();
			return true;
		}

		boolean consumed = target.onPointerDown(event);
		pressed = consumed ? target : null;
		if (consumed && target instanceof Focusable focusable) {
			focus.request(focusable);
		} else {
			focus.clear();
		}
		if (consumed && event.button() == PointerButton.LEFT) {
			lastClickTarget = target;
			lastClickNanos = now;
			lastClickX = event.x();
			lastClickY = event.y();
			hasLastClick = true;
		} else {
			clearClickSequence();
		}
		return true;
	}

	private boolean isDoubleClick(Widget target, PointerEvent event, long now) {
		if (event.button() != PointerButton.LEFT || !hasLastClick || lastClickTarget != target) {
			return false;
		}
		long elapsed = now - lastClickNanos;
		if (elapsed < 0L || elapsed > DOUBLE_CLICK_NANOS) {
			return false;
		}
		float dx = event.x() - lastClickX;
		float dy = event.y() - lastClickY;
		return dx * dx + dy * dy <= DOUBLE_CLICK_DISTANCE * DOUBLE_CLICK_DISTANCE;
	}

	private void clearClickSequence() {
		lastClickTarget = null;
		lastClickNanos = 0L;
		lastClickX = 0.0f;
		lastClickY = 0.0f;
		hasLastClick = false;
	}

	public boolean mouseDragged(PointerEvent event) {
		if (pressed != null) {
			pressed.invalidate();
		}
		if (pressedWindow != null) {
			pressedWindow.invalidate();
		}
		if (overlayPressed) {
			return pressed == null || pressed.onPointerDrag(event);
		}
		if (windows.isInteracting()) {
			return windows.dragTo(event.x(), event.y());
		}
		if (pressed != null) {
			return pressed.onPointerDrag(event);
		}
		return false;
	}

	public boolean mouseReleased(PointerEvent event) {
		invalidateWindows();
		if (overlayPressed) {
			if (pressed != null) {
				pressed.onPointerUp(event);
			}
			pressed = null;
			pressedWindow = null;
			overlayPressed = false;
			return true;
		}
		boolean handled = false;

		if (windows.isInteracting()) {
			windows.release();
			handled = true;
		}
		if (pressed != null) {
			handled |= pressed.onPointerUp(event);
			pressed = null;
		}
		pressedWindow = null;
		return handled;
	}

	public boolean scroll(PointerEvent event, float delta) {
		invalidateWindows();
		Overlay overlay = windows.topOverlayAt(event.x(), event.y());
		if (overlay != null) {
			overlay.scroll(event, delta);
			return true;
		}
		if (windows.hasOverlays()) {
			return true;
		}
		Window window = windows.topAt(event.x(), event.y());
		if (window == null) {
			return false;
		}
		Widget target = window.hitTestDeep(event.x(), event.y());
		while (target != null) {
			if (target.onScroll(delta)) {
				return true;
			}
			target = target.parent();
		}
		return false;
	}

	/**
	 * Discrete events are rare and can reach any window (focus moves, overlays
	 * close, listeners update other widgets), so they conservatively mark every
	 * window changed. Per-frame pointer moves go through {@link HoverRouter},
	 * which only touches widgets whose hover state changes.
	 */
	private void invalidateWindows() {
		for (Window window : windows.windows()) {
			window.invalidate();
		}
	}

	public boolean click(PointerEvent event) {
		boolean down = mousePressed(event);
		boolean up = mouseReleased(event);
		return down || up;
	}

	public boolean keyPressed(KeyInput event) {
		invalidateWindows();
		Overlay overlay = windows.topOverlay();
		if (overlay != null && overlay.keyPressed(event)) {
			return true;
		}
		if (overlay != null && event.key() == KeyInput.KEY_ESCAPE) {
			windows.removeOverlay(overlay);
			focus.clear();
			return true;
		}
		if (event.key() == KeyInput.KEY_TAB && !event.controlDown() && !event.altDown()) {
			return traverseFocus(event.shiftDown());
		}
		return focus.keyPressed(event);
	}

	public boolean charTyped(char character) {
		return charTyped((int) character);
	}

	public boolean charTyped(int codePoint) {
		invalidateWindows();
		return focus.charTyped(codePoint);
	}

	public boolean preeditChanged(PreeditEvent event) {
		invalidateWindows();
		return event != null && focus.preeditChanged(event);
	}

	public boolean commitPreedit(String text) {
		invalidateWindows();
		return focus.commitPreedit(text);
	}

	public boolean cancelPreedit() {
		invalidateWindows();
		return focus.cancelPreedit();
	}

	/**
	 * Moves through mounted controls in visual reading order. Overlays own the
	 * traversal while open; otherwise the focused window, or the top window, is
	 * used as the scope.
	 */
	public boolean traverseFocus(boolean backwards) {
		invalidateWindows();
		Widget root = traversalRoot();
		if (root == null) {
			return false;
		}
		List<Focusable> candidates = new ArrayList<>();
		collectFocusables(root, candidates);
		candidates.sort(Comparator
			.comparingDouble((Focusable focusable) -> focusableBounds(focusable).y())
			.thenComparingDouble(focusable -> focusableBounds(focusable).x())
			.thenComparing(focusable -> focusableId(focusable)));
		if (candidates.isEmpty()) {
			return false;
		}

		int current = candidates.indexOf(focus.current());
		int next;
		if (current < 0) {
			next = backwards ? candidates.size() - 1 : 0;
		} else if (backwards) {
			next = Math.floorMod(current - 1, candidates.size());
		} else {
			next = (current + 1) % candidates.size();
		}
		focus.request(candidates.get(next));
		return true;
	}

	private Widget traversalRoot() {
		Overlay overlay = windows.topOverlay();
		if (overlay != null) {
			return overlay.content();
		}

		Focusable focused = focus.current();
		if (focused instanceof Widget widget) {
			Widget ancestor = widget;
			while (ancestor != null && !(ancestor instanceof Window)) {
				ancestor = ancestor.parent();
			}
			if (ancestor instanceof Window window && window.visible()) {
				return window;
			}
		}

		List<Window> all = windows.windows();
		for (int i = all.size() - 1; i >= 0; i--) {
			Window window = all.get(i);
			if (window.visible()) {
				return window;
			}
		}
		return null;
	}

	private static void collectFocusables(Widget widget, List<Focusable> output) {
		if (widget == null || !traversable(widget)) {
			return;
		}
		if (widget instanceof Focusable focusable) {
			output.add(focusable);
		}
		if (widget instanceof Window window) {
			collectFocusables(window.body(), output);
			return;
		}
		if (widget instanceof Container container) {
			for (Widget child : container.children()) {
				collectFocusables(child, output);
			}
		}
	}

	private static boolean traversable(Widget widget) {
		Widget current = widget;
		while (current != null) {
			if (!current.visible() || !current.enabled()) {
				return false;
			}
			current = current.parent();
		}
		Rect bounds = widget.bounds();
		Rect clipped = widget.clippedBounds();
		return !bounds.isEmpty() && !clipped.isEmpty() && bounds.intersects(clipped);
	}

	private static Rect focusableBounds(Focusable focusable) {
		return focusable instanceof Widget widget ? widget.bounds() : Rect.ZERO;
	}

	private static String focusableId(Focusable focusable) {
		return focusable instanceof Widget widget ? widget.id() : focusable.getClass().getName();
	}
}
