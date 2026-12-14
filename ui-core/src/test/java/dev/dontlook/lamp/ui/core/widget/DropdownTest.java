package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.input.FocusStack;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.input.UiInputRouter;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DropdownTest {
	private WindowManager windows;
	private Window window;
	private Dropdown dropdown;
	private FocusStack focus;
	private UiInputRouter router;

	@BeforeEach
	void setUp() {
		windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 500.0f, 360.0f));
		window = new Window("settings", "Settings", 320.0f, 260.0f);
		dropdown = window.add(new Dropdown("mode")
			.options(List.of("Performance", "Balanced", "Quality", "Cinematic"))
			.selected("Balanced"));
		windows.add(window);
		windows.layout();
		focus = new FocusStack();
		router = new UiInputRouter(windows, focus);
	}

	@Test
	void opensAboveWindowAndSelectsPopupOption() {
		List<String> changes = new ArrayList<>();
		dropdown.onChanged(changes::add);
		assertTrue(dropdown.openFromParent(windows));
		assertTrue(dropdown.open());
		assertNotNull(windows.topOverlay());
		assertEquals(dropdown.popup(), windows.topOverlay().content());

		Rect popup = dropdown.popupBounds();
		assertTrue(dropdown.select(dropdown.optionAt(popup.x() + 4.0f, popup.y() + Dropdown.OPTION_HEIGHT * 2.5f)));
		assertEquals("Quality", dropdown.selectedValue());
		assertEquals(List.of("Quality"), changes);
		assertFalse(dropdown.open());
		assertTrue(windows.allOverlays().isEmpty());
	}

	@Test
	void keyboardNavigatesAndCommitsHighlightedOption() {
		assertTrue(dropdown.openFromParent(windows));
		dropdown.close();
		dropdown.onFocusGained();
		assertTrue(dropdown.onKeyPressed(key(KeyInput.KEY_DOWN)));
		assertTrue(dropdown.open());
		assertEquals(2, dropdown.highlightedIndex());

		assertTrue(dropdown.onKeyPressed(key(KeyInput.KEY_DOWN)));
		assertEquals(3, dropdown.highlightedIndex());
		assertTrue(dropdown.onKeyPressed(key(KeyInput.KEY_ENTER)));
		assertEquals("Cinematic", dropdown.selectedValue());
		assertFalse(dropdown.open());
	}

	@Test
	void longListScrollKeepsKeyboardHighlightVisible() {
		dropdown.options(List.of("0", "1", "2", "3", "4", "5", "6", "7", "8", "9"))
			.maxVisibleOptions(4)
			.selected("0");
		dropdown.onFocusGained();
		for (int i = 0; i < 8; i++) {
			assertTrue(dropdown.onKeyPressed(key(KeyInput.KEY_DOWN)));
		}
		assertEquals(8, dropdown.highlightedIndex());
		assertEquals(5, dropdown.scrollIndex());
		assertEquals(4, dropdown.visibleOptionCount());
	}

	@Test
	void outsideClickClosesPopupWithoutChangingSelection() {
		assertTrue(dropdown.openFromParent(windows));
		String before = dropdown.selectedValue();

		PointerEvent outside = new PointerEvent(480.0f, 340.0f, PointerButton.LEFT, 0);
		assertTrue(router.mousePressed(outside));
		assertTrue(router.mouseReleased(outside));
		assertFalse(dropdown.open());
		assertEquals(before, dropdown.selectedValue());
		assertTrue(windows.allOverlays().isEmpty());
	}

	@Test
	void popupClickRoutesThroughOverlayAndFocus() {
		assertTrue(dropdown.openFromParent(windows));
		windows.layout();
		Rect popup = dropdown.popupBounds();
		float x = popup.x() + 10.0f;
		float y = popup.y() + Dropdown.OPTION_HEIGHT * 3.5f;
		PointerEvent click = new PointerEvent(x, y, PointerButton.LEFT, 0);

		assertTrue(router.mousePressed(click));
		assertEquals("Cinematic", dropdown.selectedValue());
		assertFalse(dropdown.open());
	}

	@Test
	void disabledOrEmptyDropdownDoesNotOpen() {
		dropdown.enabled(false);
		assertFalse(dropdown.openFromParent(windows));
		assertTrue(windows.allOverlays().isEmpty());

		Dropdown empty = window.add(new Dropdown("empty"));
		windows.layout();
		assertFalse(empty.openFromParent(windows));
		assertNull(empty.selectedValue());
		assertFalse(empty.onPointerDown(new PointerEvent(20.0f, 20.0f, PointerButton.LEFT, 0)));
	}

	private static KeyInput key(int code) {
		return new KeyInput(code, 0, 0, false);
	}
}
