package dev.dontlook.lamp.ui.core.input;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.TextInput;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HoverRouterTest {
	@Test
	void tracksWidgetHoverAndRequestedCursorThroughStack() {
		WindowManager windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 500.0f, 320.0f));
		Window window = new Window("main", "Main", 280.0f, 220.0f);
		Button button = window.add(new Button("apply", "Apply"));
		TextInput input = window.add(new TextInput("query", "hello"));
		windows.add(window);
		windows.layout();

		HoverRouter hover = new HoverRouter(windows);
		hover.mouseMoved(centerX(button.bounds()), centerY(button.bounds()));
		assertSame(button, hover.hoveredWidget());
		assertTrue(button.hovered());
		assertEquals(Window.Cursor.POINTER, hover.cursor());

		hover.mouseMoved(centerX(input.bounds()), centerY(input.bounds()));
		assertFalse(button.hovered());
		assertTrue(input.hovered());
		assertSame(input, hover.hoveredWidget());
		assertEquals(Window.Cursor.TEXT, hover.cursor());

		hover.mouseMoved(window.headerBounds().x() + 8.0f, window.headerBounds().y() + 8.0f);
		assertFalse(input.hovered());
		assertNull(hover.hoveredWidget());
		assertSame(window, hover.hoveredWindow());
		assertEquals(Window.Cursor.MOVE, hover.cursor());

		hover.mouseMoved(480.0f, 300.0f);
		assertNull(hover.hoveredWindow());
		assertEquals(Window.Cursor.DEFAULT, hover.cursor());
	}

	@Test
	void chromeButtonsOverrideHeaderCursorAndClearOnExit() {
		WindowManager windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 400.0f, 300.0f));
		Window window = new Window("main", "Main", 260.0f, 180.0f);
		windows.add(window);
		windows.layout();

		HoverRouter hover = new HoverRouter(windows);
		Rect close = window.closeButtonBounds();
		hover.mouseMoved(centerX(close), centerY(close));
		assertTrue(window.isChromeHovered(Window.ChromePart.CLOSE));
		assertEquals(Window.Cursor.POINTER, hover.cursor());

		hover.clear();
		assertFalse(window.isChromeHovered(Window.ChromePart.CLOSE));
		assertNull(hover.hoveredWindow());
		assertEquals(Window.Cursor.DEFAULT, hover.cursor());
	}

	private static float centerX(Rect rect) {
		return rect.x() + rect.width() * 0.5f;
	}

	private static float centerY(Rect rect) {
		return rect.y() + rect.height() * 0.5f;
	}
}
