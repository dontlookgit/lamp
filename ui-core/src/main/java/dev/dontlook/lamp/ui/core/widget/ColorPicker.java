package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.ColorUtil;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.Focusable;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.window.Overlay;
import dev.dontlook.lamp.ui.core.window.WindowManager;

import java.util.Locale;
import java.util.function.Consumer;

/** HSV + alpha color picker with a popup editor and hex entry. */
public final class ColorPicker extends Widget implements Focusable {
	private static final float POPUP_WIDTH = 240.0f;
	private static final float POPUP_HEIGHT = 204.0f;
	private static final float PADDING = 12.0f;
	private static final float PLANE_HEIGHT = 108.0f;
	private static final float BAR_HEIGHT = 14.0f;
	private static final float HEX_HEIGHT = 22.0f;

	private int color;
	private float hue;
	private float saturation;
	private float value;
	private float alpha;

	private Consumer<Integer> onChanged;
	private WindowManager windows;
	private Window owner;
	private Overlay overlay;
	private Popup popup;
	private boolean hovered;
	private boolean focused;

	private boolean hexEditing;
	private String hexBuffer = "";

	public ColorPicker(String id, int initialColor) {
		super(id);
		setColor(initialColor);
	}

	public ColorPicker onChanged(Consumer<Integer> listener) {
		invalidate();
		onChanged = listener;
		return this;
	}

	public int color() {
		return color;
	}

	public ColorPicker color(int value) {
		invalidate();
		setColor(value);
		return this;
	}

	public float hue() {
		return hue;
	}

	public float saturation() {
		return saturation;
	}

	public float valueComponent() {
		return value;
	}

	public float alpha() {
		return alpha;
	}

	public String hex() {
		return formatHex(color);
	}

	public boolean hovered() {
		return hovered;
	}

	public ColorPicker setHovered(boolean newHovered) {
		if (hovered != newHovered) {
			invalidate();
		}
		hovered = newHovered;
		return this;
	}

	public boolean focused() {
		return focused;
	}

	public ColorPicker manager(WindowManager value) {
		invalidate();
		windows = value;
		return this;
	}

	public boolean open() {
		return overlay != null && overlay.open();
	}

	public Popup popup() {
		return popup;
	}

	public boolean hexEditing() {
		return hexEditing;
	}

	public String hexBuffer() {
		return hexBuffer;
	}

	public Rect popupBounds() {
		if (windows == null) {
			return Rect.ZERO;
		}
		float x = Math.min(bounds.x(), Math.max(0.0f, windows.viewport().width() - POPUP_WIDTH));
		float below = bounds.bottom() + 6.0f;
		float y = below + POPUP_HEIGHT <= windows.viewport().height()
			? below
			: Math.max(0.0f, bounds.y() - POPUP_HEIGHT - 6.0f);
		return new Rect(x, y, POPUP_WIDTH, POPUP_HEIGHT);
	}

	public Rect planeBounds() {
		Rect popupBounds = popup == null ? popupBounds() : popup.bounds();
		return new Rect(
			popupBounds.x() + PADDING,
			popupBounds.y() + PADDING,
			popupBounds.width() - PADDING * 2.0f,
			PLANE_HEIGHT
		);
	}

	public Rect hueBarBounds() {
		Rect popupBounds = popup == null ? popupBounds() : popup.bounds();
		return new Rect(
			popupBounds.x() + PADDING,
			planeBounds().bottom() + 10.0f,
			popupBounds.width() - PADDING * 2.0f,
			BAR_HEIGHT
		);
	}

	public Rect alphaBarBounds() {
		Rect hueBar = hueBarBounds();
		return new Rect(hueBar.x(), hueBar.bottom() + 8.0f, hueBar.width(), BAR_HEIGHT);
	}

	public Rect hexBounds() {
		Rect alphaBar = alphaBarBounds();
		return new Rect(
			alphaBar.x(),
			alphaBar.bottom() + 8.0f,
			alphaBar.width(),
			HEX_HEIGHT
		);
	}

	public boolean open(WindowManager manager, Window ownerWindow) {
		invalidate();
		if (!enabled()) {
			return false;
		}
		windows = manager;
		owner = ownerWindow;
		if (open()) {
			return true;
		}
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

	public boolean editHex() {
		if (!enabled() || !open()) {
			return false;
		}
		hexEditing = true;
		hexBuffer = formatHex(color);
		return true;
	}

	public boolean commitHex() {
		if (!hexEditing) {
			return false;
		}
		String candidate = hexBuffer.strip();
		if (candidate.startsWith("#")) {
			candidate = candidate.substring(1);
		}
		if (candidate.length() != 6 && candidate.length() != 8) {
			return false;
		}
		try {
			int parsed = (int) Long.parseLong(candidate, 16);
			if (candidate.length() == 6) {
				parsed |= 0xFF000000;
			}
			hexEditing = false;
			applyColor(parsed);
			return true;
		} catch (NumberFormatException ignored) {
			return false;
		}
	}

	public void cancelHex() {
		hexEditing = false;
		hexBuffer = "";
	}

	public boolean updateFromPopup(float x, float y, DragArea area) {
		invalidate();
		switch (area) {
			case PLANE -> {
				Rect plane = planeBounds();
				saturation = Math.clamp((x - plane.x()) / Math.max(plane.width(), 1.0f), 0.0f, 1.0f);
				value = 1.0f - Math.clamp((y - plane.y()) / Math.max(plane.height(), 1.0f), 0.0f, 1.0f);
			}
			case HUE -> {
				Rect bar = hueBarBounds();
				hue = Math.clamp((x - bar.x()) / Math.max(bar.width(), 1.0f), 0.0f, 1.0f);
			}
			case ALPHA -> {
				Rect bar = alphaBarBounds();
				alpha = Math.clamp((x - bar.x()) / Math.max(bar.width(), 1.0f), 0.0f, 1.0f);
			}
			case NONE -> {
				return false;
			}
		}
		applyHsv();
		return true;
	}

	@Override
	public Size measure(Constraints constraints) {
		return constrain(constraints, 160.0f, 28.0f);
	}

	@Override
	public boolean onPointerDown(PointerEvent event) {
		invalidate();
		if (!enabled() || event.button() != PointerButton.LEFT) {
			return false;
		}
		return windows != null && !open() && openFromParent(windows);
	}

	@Override
	public boolean onKeyPressed(KeyInput event) {
		invalidate();
		if (!enabled() || !focused) {
			return false;
		}
		if (event.key() == KeyInput.KEY_ENTER && windows != null) {
			return openFromParent(windows);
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

	private void applyColor(int value) {
		color = value;
		float[] hsv = rgbToHsv(value);
		hue = hsv[0];
		saturation = hsv[1];
		this.value = hsv[2];
		alpha = ColorUtil.alpha(value) / 255.0f;
		notifyChanged();
	}

	private void setColor(int value) {
		color = value;
		float[] hsv = rgbToHsv(value);
		hue = hsv[0];
		saturation = hsv[1];
		this.value = hsv[2];
		alpha = ColorUtil.alpha(value) / 255.0f;
	}

	private void applyHsv() {
		color = hsvToRgb(hue, saturation, value, Math.round(alpha * 255.0f));
		notifyChanged();
	}

	private void notifyChanged() {
		if (onChanged != null) {
			onChanged.accept(color);
		}
	}

	private void onOverlayClosed() {
		overlay = null;
		popup = null;
		cancelHex();
	}

	private static float[] rgbToHsv(int argb) {
		float r = ColorUtil.red(argb) / 255.0f;
		float g = ColorUtil.green(argb) / 255.0f;
		float b = ColorUtil.blue(argb) / 255.0f;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float delta = max - min;
		float h = 0.0f;
		if (delta > 0.00001f) {
			if (max == r) {
				h = ((g - b) / delta) % 6.0f;
			} else if (max == g) {
				h = (b - r) / delta + 2.0f;
			} else {
				h = (r - g) / delta + 4.0f;
			}
			h /= 6.0f;
			if (h < 0.0f) {
				h += 1.0f;
			}
		}
		return new float[]{h, max == 0.0f ? 0.0f : delta / max, max};
	}

	private static int hsvToRgb(float h, float s, float v, int alpha) {
		float hue = h - (float) Math.floor(h);
		float saturation = Math.clamp(s, 0.0f, 1.0f);
		float brightness = Math.clamp(v, 0.0f, 1.0f);
		float chroma = brightness * saturation;
		float x = chroma * (1.0f - Math.abs((hue * 6.0f) % 2.0f - 1.0f));
		float m = brightness - chroma;
		float r;
		float g;
		float b;
		int sector = (int) Math.floor(hue * 6.0f);
		switch (sector) {
			case 0 -> {
				r = chroma;
				g = x;
				b = 0.0f;
			}
			case 1 -> {
				r = x;
				g = chroma;
				b = 0.0f;
			}
			case 2 -> {
				r = 0.0f;
				g = chroma;
				b = x;
			}
			case 3 -> {
				r = 0.0f;
				g = x;
				b = chroma;
			}
			case 4 -> {
				r = x;
				g = 0.0f;
				b = chroma;
			}
			default -> {
				r = chroma;
				g = 0.0f;
				b = x;
			}
		}
		return ColorUtil.argb(
			alpha,
			Math.round((r + m) * 255.0f),
			Math.round((g + m) * 255.0f),
			Math.round((b + m) * 255.0f)
		);
	}

	public static int pureHue(float hue, int alpha) {
		return hsvToRgb(hue, 1.0f, 1.0f, alpha);
	}

	public static int hsvColor(float hue, float saturation, float value, int alpha) {
		return hsvToRgb(hue, saturation, value, alpha);
	}

	private static String formatHex(int argb) {
		return String.format(Locale.ROOT, "%08X", argb);
	}

	public enum DragArea {
		NONE,
		PLANE,
		HUE,
		ALPHA
	}

	/** Full popup hit surface; owns drag capture and hex text editing. */
	public static final class Popup extends Widget implements Focusable {
		private final ColorPicker picker;
		private DragArea dragArea = DragArea.NONE;

		private Popup(String id, ColorPicker picker) {
			super(id);
			this.picker = picker;
		}

		public ColorPicker picker() {
			return picker;
		}

		public DragArea dragArea() {
			return dragArea;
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
			if (picker.hexBounds().contains(event.x(), event.y())) {
				return picker.editHex();
			}
			dragArea = areaAt(event.x(), event.y());
			return picker.updateFromPopup(event.x(), event.y(), dragArea);
		}

		@Override
		public boolean onPointerDrag(PointerEvent event) {
			return dragArea != DragArea.NONE
				&& picker.updateFromPopup(event.x(), event.y(), dragArea);
		}

		@Override
		public boolean onPointerUp(PointerEvent event) {
			boolean handled = dragArea != DragArea.NONE;
			dragArea = DragArea.NONE;
			return handled;
		}

		@Override
		public boolean onKeyPressed(KeyInput event) {
			if (!picker.hexEditing()) {
				return false;
			}
			if (event.key() == KeyInput.KEY_ENTER) {
				if (!picker.commitHex()) {
					picker.cancelHex();
				}
				return true;
			}
			if (event.key() == KeyInput.KEY_ESCAPE) {
				picker.cancelHex();
				return true;
			}
			if (event.key() == KeyInput.KEY_BACKSPACE) {
				if (!picker.hexBuffer.isEmpty()) {
					picker.hexBuffer = picker.hexBuffer.substring(0, picker.hexBuffer.length() - 1);
				}
				return true;
			}
			return false;
		}

		@Override
		public boolean onCharTyped(char character) {
			if (!picker.hexEditing() || !isHex(character)) {
				return false;
			}
			if (picker.hexBuffer.length() >= 8) {
				return false;
			}
			picker.hexBuffer += Character.toUpperCase(character);
			return true;
		}

		@Override
		public void onFocusGained() {
			picker.onFocusGained();
		}

		@Override
		public void onFocusLost() {
			picker.onFocusLost();
			dragArea = DragArea.NONE;
		}

		private DragArea areaAt(float x, float y) {
			if (picker.planeBounds().contains(x, y)) {
				return DragArea.PLANE;
			}
			if (picker.hueBarBounds().contains(x, y)) {
				return DragArea.HUE;
			}
			if (picker.alphaBarBounds().contains(x, y)) {
				return DragArea.ALPHA;
			}
			return DragArea.NONE;
		}

		private static boolean isHex(char character) {
			return (character >= '0' && character <= '9')
				|| (character >= 'a' && character <= 'f')
				|| (character >= 'A' && character <= 'F');
		}
	}
}
