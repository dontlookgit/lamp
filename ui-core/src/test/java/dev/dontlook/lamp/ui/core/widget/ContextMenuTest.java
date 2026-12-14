package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.input.UiInputRouter;
import dev.dontlook.lamp.ui.core.input.FocusStack;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContextMenuTest {
	@Test
	void actionClickClosesMenuAndReportsSelection() {
		WindowManager windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));
		Window owner = new Window("owner", "Owner", 300.0f, 220.0f);
		windows.add(owner);

		List<String> selected = new ArrayList<>();
		ContextMenu menu = ContextMenu.show(
			windows, owner, 100.0f, 100.0f, List.of("Copy", "Paste"), selected::add
		);
		windows.layout();
		assertTrue(menu.open());
		VStack content = (VStack) menu.overlay().content();
		Button paste = (Button) content.children().get(1);

		FocusStack focus = new FocusStack();
		UiInputRouter router = new UiInputRouter(windows, focus);
		PointerEvent click = new PointerEvent(
			paste.bounds().x() + 4.0f,
			paste.bounds().y() + 4.0f,
			PointerButton.LEFT,
			0
		);
		assertTrue(router.mousePressed(click));
		assertTrue(router.mouseReleased(click));
		assertEquals(List.of("Paste"), selected);
		assertFalse(menu.open());
		assertTrue(windows.allOverlays().isEmpty());
	}

	@Test
	void outsideClickDismissesWithoutSelection() {
		WindowManager windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));
		Window owner = new Window("owner", "Owner", 300.0f, 220.0f);
		windows.add(owner);
		List<String> selected = new ArrayList<>();
		ContextMenu menu = ContextMenu.show(
			windows, owner, 520.0f, 360.0f, List.of("Action"), selected::add
		);

		FocusStack focus = new FocusStack();
		UiInputRouter router = new UiInputRouter(windows, focus);
		PointerEvent outside = new PointerEvent(10.0f, 10.0f, PointerButton.LEFT, 0);
		assertTrue(router.mousePressed(outside));
		assertTrue(router.mouseReleased(outside));
		assertTrue(selected.isEmpty());
		assertFalse(menu.open());
	}
}
