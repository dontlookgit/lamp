package dev.dontlook.lamp.ui.core.window;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.widget.Window.ChromePart;
import dev.dontlook.lamp.ui.core.widget.Window.Cursor;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindowChromeTest {
	@Test
	void exposesOrderedRightAlignedChromeButtonsAndHover() {
		Window window = new Window("w", "Window", 260.0f, 180.0f);

		Rect collapse = window.collapseButtonBounds();
		Rect pin = window.pinButtonBounds();
		Rect close = window.closeButtonBounds();

		assertTrue(collapse.right() < pin.x());
		assertTrue(pin.right() < close.x());
		assertEquals(window.headerBounds().right() - 5.0f, close.right(), 0.001f);

		window.setHoveredChrome(centerX(close), centerY(close));
		assertEquals(ChromePart.CLOSE, window.hoveredChrome());
		assertEquals(Cursor.POINTER, window.requestedCursor());
		assertTrue(window.isChromeHovered(ChromePart.CLOSE));

		window.setHoveredChrome(window.headerBounds().x() + 10.0f, window.headerBounds().y() + 10.0f);
		assertEquals(ChromePart.HEADER, window.hoveredChrome());
		assertEquals(Cursor.MOVE, window.requestedCursor());

		window.setHoveredChrome(5.0f, 150.0f);
		assertEquals(ChromePart.NONE, window.hoveredChrome());
		assertEquals(Cursor.DEFAULT, window.requestedCursor());
	}

	@Test
	void buttonPressActionsFireOnlyWhenReleasedOnSameButton() {
		Window window = new Window("w", "Window", 260.0f, 180.0f);
		Rect collapse = window.collapseButtonBounds();

		assertTrue(window.pressChrome(centerX(collapse), centerY(collapse)));
		assertEquals(ChromePart.COLLAPSE, window.pressedChrome());
		assertTrue(window.releaseChrome(centerX(collapse), centerY(collapse)));
		assertTrue(window.collapsed());
		assertEquals(window.headerHeight(), window.frame().height(), 0.001f);

		Rect pin = window.pinButtonBounds();
		assertTrue(window.pressChrome(centerX(pin), centerY(pin)));
		assertTrue(window.cancelChromePress());
		assertFalse(window.pinned());

		assertTrue(window.pressChrome(centerX(pin), centerY(pin)));
		assertTrue(window.releaseChrome(1.0f, 1.0f));
		assertFalse(window.pinned());
	}

	@Test
	void toggleChromeActionsChangePinAndCollapseState() {
		Window window = new Window("w", "Window", 260.0f, 180.0f);

		assertTrue(window.performChromeAction(ChromePart.PIN));
		assertTrue(window.pinned());
		assertTrue(window.performChromeAction(ChromePart.PIN));
		assertFalse(window.pinned());

		assertTrue(window.performChromeAction(ChromePart.COLLAPSE));
		assertTrue(window.collapsed());
		assertTrue(window.performChromeAction(ChromePart.COLLAPSE));
		assertFalse(window.collapsed());
		assertEquals(180.0f, window.frame().height(), 0.001f);

		assertFalse(window.performChromeAction(ChromePart.HEADER));
		assertFalse(window.performChromeAction(ChromePart.NONE));
		assertFalse(window.performChromeAction(null));
	}

	@Test
	void closeRequestIsIdempotentAndInvokesCallback() {
		Window window = new Window("w", "Window", 260.0f, 180.0f);
		AtomicInteger closes = new AtomicInteger();
		window.onClose(closes::incrementAndGet);

		assertFalse(window.closeRequested());
		assertTrue(window.performChromeAction(ChromePart.CLOSE));
		assertTrue(window.closeRequested());
		assertEquals(1, closes.get());

		window.requestClose();
		assertEquals(1, closes.get());
		window.clearCloseRequest();
		assertFalse(window.closeRequested());
		window.requestClose();
		assertEquals(2, closes.get());
	}

	@Test
	void pointerHooksAndNarrowHeadersRouteCorrectly() {
		Window window = new Window("w", "Window", 260.0f, 180.0f);
		Rect close = window.closeButtonBounds();
		PointerEvent click = new PointerEvent(
			centerX(close),
			centerY(close),
			PointerButton.LEFT,
			0
		);

		assertTrue(window.onPointerDown(click));
		assertTrue(window.pressedChrome() == ChromePart.CLOSE);
		assertTrue(window.onPointerUp(click));
		assertTrue(window.closeRequested());

		Window narrow = new Window("narrow", "Narrow", 70.0f, 100.0f);
		assertEquals(Rect.ZERO, narrow.closeButtonBounds());
		assertEquals(ChromePart.HEADER, narrow.chromeAt(20.0f, 10.0f));
	}

	@Test
	void collapsePreservesExpandedHeightAcrossManagerArrangement() {
		Window window = new Window("w", "Window", 260.0f, 180.0f);
		window.setFrame(Rect.of(10.0f, 20.0f, 260.0f, 210.0f));
		window.setCollapsed(true);
		window.setPosition(40.0f, 50.0f);
		window.setCollapsed(false);

		assertEquals(Rect.of(40.0f, 50.0f, 260.0f, 210.0f), window.frame());
	}

	private static float centerX(Rect rect) {
		return rect.x() + rect.width() * 0.5f;
	}

	private static float centerY(Rect rect) {
		return rect.y() + rect.height() * 0.5f;
	}
}
