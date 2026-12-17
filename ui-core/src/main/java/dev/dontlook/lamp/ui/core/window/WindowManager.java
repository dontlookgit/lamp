package dev.dontlook.lamp.ui.core.window;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.widget.Window;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Floating window stack. Windows are stored bottom-to-top; hit-testing walks
 * top-to-bottom and clicking a window promotes it to the top.
 */
public final class WindowManager {
	private static final float RESIZE_EDGE = 6.0f;

	private final List<Window> windows = new ArrayList<>();
	private final List<Overlay> overlays = new ArrayList<>();
	private Rect viewport = Rect.ZERO;
	private boolean incrementalLayout = true;

	private Window active;
	private ResizeHandle activeHandle = ResizeHandle.NONE;
	private boolean moving;
	private float grabX;
	private float grabY;
	private Rect startFrame = Rect.ZERO;

	public void setViewport(Rect value) {
		viewport = value;
		for (Window window : windows) {
			clampToViewport(window);
			window.arrange(window.frame());
		}
		for (Overlay overlay : overlays) {
			overlay.layout(viewport);
		}
	}

	public Rect viewport() {
		return viewport;
	}

	public Window add(Window window) {
		windows.add(window);
		clampToViewport(window);
		window.arrange(window.frame());
		return window;
	}

	public void remove(Window window) {
		windows.remove(window);
		closeOverlays(window);
		if (active == window) {
			release();
		}
	}

	public List<Window> windows() {
		return Collections.unmodifiableList(windows);
	}

	public List<Window> pinnedWindows() {
		List<Window> pinned = new ArrayList<>();
		for (Window window : windows) {
			if (window.pinned()) {
				pinned.add(window);
			}
		}
		return pinned;
	}

	public Overlay addOverlay(Overlay overlay) {
		if (overlay == null) {
			throw new IllegalArgumentException("Overlay must not be null");
		}
		if (!windows.contains(overlay.owner())) {
			throw new IllegalArgumentException("Overlay owner must be mounted");
		}
		overlays.remove(overlay);
		overlays.add(overlay);
		overlay.owner().invalidate();
		overlay.layout(viewport);
		return overlay;
	}

	public void removeOverlay(Overlay overlay) {
		if (overlay == null) {
			return;
		}
		overlays.remove(overlay);
		overlay.close();
	}

	public void closeOverlays(Window owner) {
		for (int i = overlays.size() - 1; i >= 0; i--) {
			Overlay overlay = overlays.get(i);
			if (overlay.owner() == owner) {
				overlays.remove(i);
				overlay.close();
			}
		}
	}

	public Overlay topOverlay() {
		return overlays.isEmpty() ? null : overlays.getLast();
	}

	public Overlay topOverlayAt(float x, float y) {
		for (int i = overlays.size() - 1; i >= 0; i--) {
			Overlay overlay = overlays.get(i);
			if (overlay.contains(x, y)) {
				return overlay;
			}
		}
		return null;
	}

	public boolean hasOverlays() {
		return !overlays.isEmpty();
	}

	public List<Overlay> allOverlays() {
		return Collections.unmodifiableList(overlays);
	}

	public Window topAt(float x, float y) {
		for (int i = windows.size() - 1; i >= 0; i--) {
			Window window = windows.get(i);
			if (window.visible() && window.frame().contains(x, y)) {
				return window;
			}
		}
		return null;
	}

	public void bringToFront(Window window) {
		if (windows.remove(window)) {
			windows.add(window);
		}
	}

	public List<Window> layoutOrder() {
		return windows;
	}

	public boolean beginInteraction(Window window, float x, float y) {
		if (window == null) {
			return false;
		}
		bringToFront(window);

		ResizeHandle handle = window.resizable() && !window.collapsed()
			? ResizeHandle.at(window.frame(), x, y, RESIZE_EDGE)
			: ResizeHandle.NONE;

		boolean header = window.headerBounds().contains(x, y);
		if (!header && handle == ResizeHandle.NONE) {
			return false;
		}

		active = window;
		activeHandle = handle;
		moving = header && handle == ResizeHandle.NONE;
		grabX = x;
		grabY = y;
		startFrame = window.frame();
		return true;
	}

	public boolean isInteracting() {
		return active != null;
	}

	public boolean draggingWindow() {
		return active != null;
	}

	public boolean dragTo(float x, float y) {
		if (active == null) {
			return false;
		}

		float dx = x - grabX;
		float dy = y - grabY;

		if (moving) {
			active.setFrame(startFrame.offset(dx, dy));
		} else if (activeHandle != ResizeHandle.NONE) {
			resizeActive(dx, dy);
		}

		clampToViewport(active);
		active.arrange(active.frame());
		return true;
	}

	private void resizeActive(float dx, float dy) {
		float x = startFrame.x();
		float y = startFrame.y();
		float width = startFrame.width();
		float height = startFrame.height();
		Size min = active.minSize();

		if (activeHandle.affectsLeft()) {
			float newWidth = width - dx;
			if (newWidth >= min.width()) {
				x += dx;
				width = newWidth;
			} else {
				x = startFrame.right() - min.width();
				width = min.width();
			}
		}
		if (activeHandle.affectsRight()) {
			width = Math.max(width + dx, min.width());
		}
		if (activeHandle.affectsTop()) {
			float newHeight = height - dy;
			if (newHeight >= min.height()) {
				y += dy;
				height = newHeight;
			} else {
				y = startFrame.bottom() - min.height();
				height = min.height();
			}
		}
		if (activeHandle.affectsBottom()) {
			height = Math.max(height + dy, min.height());
		}

		active.setFrame(new Rect(x, y, width, height));
	}

	public void release() {
		active = null;
		activeHandle = ResizeHandle.NONE;
		moving = false;
	}

	/**
	 * Skips windows whose layout cannot have changed (same frame, nothing
	 * invalidated since their last arrange) unless incremental layout is off.
	 */
	public void incrementalLayout(boolean value) {
		incrementalLayout = value;
	}

	public boolean incrementalLayout() {
		return incrementalLayout;
	}

	public void layout() {
		for (Window window : windows) {
			clampToViewport(window);
			Rect frame = window.frame();
			if (!incrementalLayout || window.needsArrange(frame)) {
				window.arrange(frame);
			}
		}
		for (Overlay overlay : overlays) {
			overlay.layout(viewport);
		}
	}

	public void applyClip() {
		for (Window window : windows) {
			if (!incrementalLayout || window.needsClip(viewport)) {
				window.applyClip(viewport);
			}
		}
		for (Overlay overlay : overlays) {
			overlay.layout(viewport);
		}
	}

	public void update(float deltaSeconds) {
		for (Window window : windows) {
			if (window.visible()) {
				window.update(deltaSeconds);
			}
		}
		for (Overlay overlay : overlays) {
			overlay.update(deltaSeconds);
		}
	}

	public void clampToViewport(Window window) {
		Rect frame = window.frame();
		float maxWidth = viewport.width();
		float maxHeight = viewport.height();

		float width = Math.min(frame.width(), maxWidth);
		float height = window.collapsed()
			? Math.min(window.headerHeight(), maxHeight)
			: Math.min(frame.height(), maxHeight);

		float minWidth = Math.min(window.minSize().width(), maxWidth);
		float minHeight = window.collapsed()
			? height
			: Math.min(window.minSize().height(), maxHeight);
		width = Math.max(width, minWidth);
		height = Math.max(height, minHeight);

		float x = Math.clamp(frame.x(), 0.0f, Math.max(0.0f, maxWidth - width));
		float y = Math.clamp(frame.y(), 0.0f, Math.max(0.0f, maxHeight - height));

		window.setFrame(new Rect(x, y, width, height));
	}
}
