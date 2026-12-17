package dev.dontlook.lamp.ui.core.input;

import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.CollapsibleSection;
import dev.dontlook.lamp.ui.core.widget.ColorPicker;
import dev.dontlook.lamp.ui.core.widget.Dropdown;
import dev.dontlook.lamp.ui.core.widget.KeybindPicker;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.TextInput;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import dev.dontlook.lamp.ui.core.widget.Widget;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.WindowManager;

/**
 * Resolves pointer hover state against the top-most window. Rendering remains
 * separate; widgets only keep the boolean state their painters consume.
 */
public final class HoverRouter {
	private final WindowManager windows;

	private Widget hoveredWidget;
	private Window hoveredWindow;
	private Window.Cursor cursor = Window.Cursor.DEFAULT;

	public HoverRouter(WindowManager windows) {
		this.windows = windows;
	}

	public Widget hoveredWidget() {
		return hoveredWidget;
	}

	public Window hoveredWindow() {
		return hoveredWindow;
	}

	public Window.Cursor cursor() {
		return cursor;
	}

	public void mouseMoved(float x, float y) {
		Window window = windows.topAt(x, y);
		Widget target = null;
		if (window != null) {
			Widget hit = window.hitTestDeep(x, y);
			target = hit == window ? null : hit;
		}

		// Only touch state that changes, so an unchanged hover leaves every
		// window's revision (and therefore its cached drawing) alone.
		if (hoveredWidget != target) {
			if (hoveredWidget != null) {
				setHovered(hoveredWidget, false);
			}
			if (target != null) {
				setHovered(target, true);
			}
			hoveredWidget = target;
		}
		if (hoveredWindow != null && hoveredWindow != window) {
			hoveredWindow.setHoveredChrome(Window.ChromePart.NONE);
		}
		hoveredWindow = window;

		cursor = Window.Cursor.DEFAULT;
		if (window == null) {
			return;
		}
		window.setHoveredChrome(x, y);
		cursor = window.requestedCursor();
		if (hoveredWidget != null) {
			cursor = WidgetHoverCursor.of(hoveredWidget, cursor);
		}
	}

	public void clear() {
		clearHover();
	}

	private void clearHover() {
		if (hoveredWidget != null) {
			setHovered(hoveredWidget, false);
			hoveredWidget = null;
		}
		if (hoveredWindow != null) {
			hoveredWindow.setHoveredChrome(Window.ChromePart.NONE);
			hoveredWindow = null;
		}
		cursor = Window.Cursor.DEFAULT;
	}

	private static void setHovered(Widget widget, boolean hovered) {
		if (widget instanceof Button button) {
			button.setHovered(hovered);
		} else if (widget instanceof ToggleSwitch toggle) {
			toggle.setHovered(hovered);
		} else if (widget instanceof Slider slider) {
			slider.setHovered(hovered);
		} else if (widget instanceof TextInput input) {
			input.setHovered(hovered);
		} else if (widget instanceof Dropdown dropdown) {
			dropdown.setHovered(hovered);
		} else if (widget instanceof KeybindPicker picker) {
			picker.setHovered(hovered);
		} else if (widget instanceof ColorPicker picker) {
			picker.setHovered(hovered);
		}
	}

	private static final class WidgetHoverCursor {
		private WidgetHoverCursor() {
		}

		private static Window.Cursor of(Widget widget, Window.Cursor fallback) {
			if (widget instanceof Button || widget instanceof ToggleSwitch
				|| widget instanceof Slider || widget instanceof Dropdown
				|| widget instanceof KeybindPicker || widget instanceof CollapsibleSection
				|| widget instanceof ColorPicker) {
				return Window.Cursor.POINTER;
			}
			if (widget instanceof TextInput) {
				return Window.Cursor.TEXT;
			}
			return fallback;
		}
	}
}
