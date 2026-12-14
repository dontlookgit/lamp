package dev.dontlook.lamp.ui.core.window;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.widget.Window;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindowManagerTest {
	@Test
	void addTopAtAndPromote() {
		WindowManager manager = new WindowManager();
		manager.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));

		Window first = new Window("first", "First", 300.0f, 200.0f);
		first.setPosition(100.0f, 100.0f);
		Window second = new Window("second", "Second", 200.0f, 150.0f);
		second.setPosition(50.0f, 50.0f);

		manager.add(first);
		manager.add(second);

		assertSame(second, manager.topAt(60.0f, 60.0f));
		assertSame(first, manager.topAt(350.0f, 250.0f));

		manager.bringToFront(first);
		assertSame(first, manager.topAt(150.0f, 150.0f));
		assertSame(first, manager.windows().get(manager.windows().size() - 1));
	}

	@Test
	void draggingMovesAndClampsToViewport() {
		WindowManager manager = new WindowManager();
		manager.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));

		Window window = new Window("w", "Window", 300.0f, 200.0f);
		window.setPosition(100.0f, 100.0f);
		manager.add(window);

		assertTrue(manager.beginInteraction(window, 150.0f, 110.0f));
		assertTrue(manager.dragTo(200.0f, 160.0f));
		assertEquals(Rect.of(150.0f, 150.0f, 300.0f, 200.0f), window.frame());

		manager.dragTo(10_000.0f, 10_000.0f);
		assertEquals(Rect.of(300.0f, 200.0f, 300.0f, 200.0f), window.frame());
		manager.release();
		assertFalse(manager.isInteracting());
	}

	@Test
	void cornerResizeHonoursMinimumSize() {
		WindowManager manager = new WindowManager();
		manager.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));

		Window window = new Window("w", "Window", 300.0f, 200.0f);
		window.minSize(120.0f, 80.0f);
		window.setPosition(100.0f, 100.0f);
		manager.add(window);

		assertTrue(manager.beginInteraction(window, 398.0f, 298.0f));
		manager.dragTo(448.0f, 348.0f);
		assertEquals(350.0f, window.frame().width(), 0.001f);
		assertEquals(250.0f, window.frame().height(), 0.001f);

		manager.dragTo(-1000.0f, -1000.0f);
		assertTrue(window.frame().width() >= 120.0f);
		assertTrue(window.frame().height() >= 80.0f);
		manager.release();
	}

	@Test
	void collapseAndPin() {
		WindowManager manager = new WindowManager();
		manager.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));

		Window window = new Window("w", "Window", 300.0f, 200.0f);
		window.setPosition(100.0f, 100.0f);
		manager.add(window);

		window.setCollapsed(true);
		assertEquals(window.headerHeight(), window.frame().height(), 0.001f);
		assertTrue(manager.topAt(120.0f, 110.0f) == window);

		window.setPinned(true);
		assertEquals(1, manager.pinnedWindows().size());
		assertSame(window, manager.pinnedWindows().getFirst());
	}
}
