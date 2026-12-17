package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.Focusable;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.text.TextMetrics;
import dev.dontlook.lamp.ui.core.window.Overlay;
import dev.dontlook.lamp.ui.core.window.WindowManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Selected-value control backed by the overlay layer. The popup is a separate
 * widget arranged above windows and closes through the manager/router.
 */
public final class Dropdown extends Widget implements Focusable {
	public static final float OPTION_HEIGHT = 24.0f;

	private final List<String> options = new ArrayList<>();
	private int selectedIndex = -1;
	private int highlightedIndex = -1;
	private int scrollIndex;
	private int maxVisibleOptions = 6;

	private Consumer<String> onChanged;
	private WindowManager windows;
	private Window owner;
	private Overlay overlay;
	private Popup popup;
	private boolean hovered;
	private boolean focused;

	public Dropdown(String id) {
		super(id);
	}

	public Dropdown options(List<String> values) {
		invalidate();
		options.clear();
		if (values != null) {
			for (String value : values) {
				if (value != null) {
					options.add(value);
				}
			}
		}
		if (options.isEmpty()) {
			selectedIndex = -1;
			highlightedIndex = -1;
			scrollIndex = 0;
		} else {
			selectedIndex = Math.clamp(selectedIndex, 0, options.size() - 1);
			highlightedIndex = selectedIndex;
			ensureHighlightedVisible();
		}
		return this;
	}

	public List<String> options() {
		return List.copyOf(options);
	}

	public Dropdown onChanged(Consumer<String> listener) {
		invalidate();
		onChanged = listener;
		return this;
	}

	public Dropdown selected(String value) {
		invalidate();
		int index = options.indexOf(value);
		if (index >= 0) {
			selectedIndex = index;
			highlightedIndex = index;
			ensureHighlightedVisible();
		}
		return this;
	}

	public String selectedValue() {
		return selectedIndex < 0 || selectedIndex >= options.size() ? null : options.get(selectedIndex);
	}

	public int selectedIndex() {
		return selectedIndex;
	}

	public int highlightedIndex() {
		return highlightedIndex;
	}

	public int scrollIndex() {
		return scrollIndex;
	}

	public int visibleOptionCount() {
		return Math.min(maxVisibleOptions, options.size());
	}

	public Dropdown maxVisibleOptions(int value) {
		invalidate();
		maxVisibleOptions = Math.max(1, value);
		ensureHighlightedVisible();
		return this;
	}

	public Dropdown manager(WindowManager value) {
		invalidate();
		windows = value;
		return this;
	}

	public boolean open() {
		return overlay != null && overlay.open();
	}

	public boolean hovered() {
		return hovered;
	}

	public Dropdown setHovered(boolean value) {
		if (hovered != value) {
			invalidate();
		}
		hovered = value;
		return this;
	}

	public boolean focused() {
		return focused;
	}

	public Popup popup() {
		return popup;
	}

	public Rect popupBounds() {
		if (windows == null || options.isEmpty()) {
			return Rect.ZERO;
		}
		float viewportHeight = windows.viewport().height();
		float height = visibleOptionCount() * OPTION_HEIGHT;
		float below = bounds.bottom() + 2.0f;
		float y = below + height <= viewportHeight ? below : Math.max(0.0f, bounds.y() - height - 2.0f);
		float width = Math.max(bounds.width(), 180.0f);
		float x = Math.min(bounds.x(), Math.max(0.0f, windows.viewport().width() - width));
		return new Rect(x, y, width, height);
	}

	public boolean open(WindowManager manager, Window ownerWindow) {
		invalidate();
		if (!enabled() || options.isEmpty()) {
			return false;
		}
		windows = manager;
		owner = ownerWindow;
		if (open()) {
			return true;
		}
		highlightedIndex = Math.max(selectedIndex, 0);
		ensureHighlightedVisible();
		popup = new Popup(id() + ".popup", this);
		Rect popupBounds = popupBounds();
		if (popupBounds.isEmpty()) {
			return false;
		}
		overlay = new Overlay(id() + ".overlay", owner, popup, popupBounds);
		overlay.onClosed(this::onOverlayClosed);
		windows.addOverlay(overlay);
		windows.layout();
		return true;
	}

	public boolean openFromParent(WindowManager manager) {
		invalidate();
		Widget current = parent();
		while (current != null && !(current instanceof Window)) {
			current = current.parent();
		}
		return current instanceof Window window && open(manager, window);
	}

	public void close() {
		invalidate();
		if (windows != null && overlay != null) {
			windows.removeOverlay(overlay);
		} else {
			onOverlayClosed();
		}
	}

	/** Index within the full option list at popup-local coordinates. */
	public int optionAt(float x, float y) {
		Rect bounds = popup == null ? popupBounds() : popup.bounds();
		if (!bounds.contains(x, y)) {
			return -1;
		}
		int row = (int) ((y - bounds.y()) / OPTION_HEIGHT);
		int index = scrollIndex + row;
		return index >= 0 && index < options.size() ? index : -1;
	}

	public boolean select(int index) {
		invalidate();
		if (!enabled() || index < 0 || index >= options.size()) {
			return false;
		}
		boolean changed = selectedIndex != index;
		selectedIndex = index;
		highlightedIndex = index;
		ensureHighlightedVisible();
		close();
		if (changed && onChanged != null) {
			onChanged.accept(options.get(index));
		}
		return true;
	}

	public boolean scrollBy(float rows) {
		invalidate();
		int before = scrollIndex;
		int maximum = Math.max(0, options.size() - visibleOptionCount());
		scrollIndex = Math.clamp(scrollIndex + Math.round(rows), 0, maximum);
		return scrollIndex != before;
	}

	@Override
	public String displayText() {
		String selected = selectedValue();
		return selected == null ? "" : selected;
	}

	@Override
	public Size measure(Constraints constraints) {
		float width = 160.0f;
		for (String option : options) {
			width = Math.max(width, TextMetrics.APPROXIMATE.width(option, 11.0f) + 44.0f);
		}
		return constrain(constraints, width, 28.0f);
	}

	@Override
	public boolean onPointerDown(PointerEvent event) {
		invalidate();
		if (!enabled() || event.button() != PointerButton.LEFT) {
			return false;
		}
		if (!open() && windows != null) {
			return openFromParent(windows);
		}
		return false;
	}

	@Override
	public boolean onKeyPressed(KeyInput event) {
		invalidate();
		if (!enabled() || !focused) {
			return false;
		}
		if (event.key() == KeyInput.KEY_ENTER) {
			if (!open()) {
				return windows != null && openFromParent(windows);
			}
			return select(highlightedIndex);
		}
		if (event.key() == KeyInput.KEY_ESCAPE && open()) {
			close();
			return true;
		}
		if (event.key() == KeyInput.KEY_DOWN) {
			return moveHighlight(1);
		}
		if (event.key() == KeyInput.KEY_UP) {
			return moveHighlight(-1);
		}
		if (event.key() == KeyInput.KEY_HOME) {
			return setHighlight(0);
		}
		if (event.key() == KeyInput.KEY_END) {
			return setHighlight(options.size() - 1);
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

	private boolean moveHighlight(int delta) {
		if (options.isEmpty()) {
			return false;
		}
		if (!open() && windows != null && !openFromParent(windows)) {
			return false;
		}
		return setHighlight(Math.clamp(highlightedIndex + delta, 0, options.size() - 1));
	}

	private boolean setHighlight(int index) {
		if (index < 0 || index >= options.size()) {
			return false;
		}
		highlightedIndex = index;
		ensureHighlightedVisible();
		return true;
	}

	private void ensureHighlightedVisible() {
		if (highlightedIndex < 0 || options.isEmpty()) {
			scrollIndex = 0;
			return;
		}
		if (highlightedIndex < scrollIndex) {
			scrollIndex = highlightedIndex;
		} else if (highlightedIndex >= scrollIndex + visibleOptionCount()) {
			scrollIndex = highlightedIndex - visibleOptionCount() + 1;
		}
		scrollIndex = Math.clamp(
			scrollIndex,
			0,
			Math.max(0, options.size() - visibleOptionCount())
		);
	}

	private void onOverlayClosed() {
		overlay = null;
		popup = null;
		scrollIndex = Math.clamp(
			scrollIndex,
			0,
			Math.max(0, options.size() - visibleOptionCount())
		);
	}

	/** Transparent full-popup hit surface that paints through Dropdown state. */
	public static final class Popup extends Widget implements Focusable {
		private final Dropdown dropdown;

		private Popup(String id, Dropdown dropdown) {
			super(id);
			this.dropdown = dropdown;
		}

		public Dropdown dropdown() {
			return dropdown;
		}

		@Override
		public Size measure(Constraints constraints) {
			return constrain(constraints, constraints.maxWidth(), constraints.maxHeight());
		}

		@Override
		public boolean onPointerDown(PointerEvent event) {
			if (event.button() != PointerButton.LEFT) {
				return false;
			}
			int index = dropdown.optionAt(event.x(), event.y());
			return index >= 0 && dropdown.select(index);
		}

		@Override
		public boolean onScroll(float delta) {
			return dropdown.scrollBy(-delta);
		}

		@Override
		public boolean onKeyPressed(KeyInput event) {
			return dropdown.onKeyPressed(event);
		}

		@Override
		public void onFocusGained() {
			dropdown.onFocusGained();
		}

		@Override
		public void onFocusLost() {
			dropdown.onFocusLost();
		}
	}
}
