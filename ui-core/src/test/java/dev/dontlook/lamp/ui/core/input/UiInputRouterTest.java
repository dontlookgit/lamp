package dev.dontlook.lamp.ui.core.input;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.widget.Widget;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiInputRouterTest {
	private static final class ClickWidget extends Widget implements Focusable {
		int downs;
		int ups;
		int keys;
		int doubleClicks;
		boolean focused;
		boolean consumeDoubleClick = true;

		private ClickWidget(String id) {
			super(id);
		}

		@Override
		public Size measure(Constraints constraints) {
			return constrain(constraints, 100.0f, 50.0f);
		}

		@Override
		public boolean onPointerDown(PointerEvent event) {
			downs++;
			return true;
		}

		@Override
		public boolean onPointerUp(PointerEvent event) {
			ups++;
			return true;
		}

		@Override
		public boolean onDoubleClick(PointerEvent event) {
			doubleClicks++;
			return consumeDoubleClick;
		}

		@Override
		public void onFocusGained() {
			focused = true;
		}

		@Override
		public void onFocusLost() {
			focused = false;
		}

		@Override
		public boolean onKeyPressed(KeyInput event) {
			keys++;
			return true;
		}
	}

	private WindowManager windows;
	private FocusStack focus;
	private UiInputRouter router;
	private Window window;
	private ClickWidget click;

	@BeforeEach
	void setUp() {
		windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));
		focus = new FocusStack();
		router = new UiInputRouter(windows, focus);

		window = new Window("w", "Window", 200.0f, 200.0f);
		window.setPosition(0.0f, 0.0f);
		click = window.add(new ClickWidget("click"));
		windows.add(window);
	}

	@Test
	void clickRoutesToWidgetAndFocus() {
		assertTrue(router.mousePressed(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0)));
		assertEquals(1, click.downs);
		assertSame(click, router.pressedWidget());
		assertSame(click, focus.current());
		assertTrue(click.focused);

		assertTrue(router.mouseReleased(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0)));
		assertEquals(1, click.ups);
		assertNull(router.pressedWidget());

		assertTrue(router.keyPressed(new KeyInput(KeyInput.KEY_A, 30, 0, false)));
		assertEquals(1, click.keys);
	}

	@Test
	void clickOutsideClearsFocus() {
		router.mousePressed(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0));
		router.mouseReleased(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0));
		assertSame(click, focus.current());

		assertFalse(router.mousePressed(new PointerEvent(500.0f, 350.0f, PointerButton.LEFT, 0)));
		assertNull(focus.current());
		assertFalse(click.focused);
	}

	@Test
	void headerDragMovesWindowWithoutClickingContent() {
		assertTrue(router.mousePressed(new PointerEvent(10.0f, 10.0f, PointerButton.LEFT, 0)));
		assertEquals(0, click.downs);
		assertNull(router.pressedWidget());

		assertTrue(router.mouseDragged(new PointerEvent(60.0f, 60.0f, PointerButton.LEFT, 0)));
		assertEquals(50.0f, window.frame().x(), 0.001f);
		assertEquals(50.0f, window.frame().y(), 0.001f);

		router.mouseReleased(new PointerEvent(60.0f, 60.0f, PointerButton.LEFT, 0));
		assertFalse(windows.isInteracting());
	}

	@Test
	void clickedLowerWindowComesToFront() {
		Window second = new Window("second", "Second", 150.0f, 150.0f);
		second.setPosition(20.0f, 20.0f);
		windows.add(second);

		assertSame(second, windows.windows().getLast());
		router.mousePressed(new PointerEvent(180.0f, 180.0f, PointerButton.LEFT, 0));
		router.mouseReleased(new PointerEvent(180.0f, 180.0f, PointerButton.LEFT, 0));

		assertSame(window, windows.windows().getLast());
	}

	@Test
	void doubleClickConsumesPointerAndKeepsFocus() {
		AtomicLong now = new AtomicLong();
		UiInputRouter timed = new UiInputRouter(windows, focus, now::get);
		PointerEvent first = new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0);

		assertTrue(timed.mousePressed(first));
		assertTrue(timed.mouseReleased(first));
		now.addAndGet(120_000_000L);

		assertTrue(timed.mousePressed(new PointerEvent(22.0f, 51.0f, PointerButton.LEFT, 0)));
		assertEquals(1, click.downs);
		assertEquals(1, click.doubleClicks);
		assertNull(timed.pressedWidget());
		assertSame(click, focus.current());

		assertTrue(timed.mousePressed(new PointerEvent(22.0f, 51.0f, PointerButton.LEFT, 0)));
		assertEquals(2, click.downs);
		assertEquals(1, click.doubleClicks);
	}

	@Test
	void doubleClickRejectsOldClicksAndDistantPointers() {
		AtomicLong now = new AtomicLong();
		UiInputRouter timed = new UiInputRouter(windows, focus, now::get);
		PointerEvent first = new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0);

		timed.mousePressed(first);
		timed.mouseReleased(first);
		now.addAndGet(301_000_000L);
		timed.mousePressed(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0));
		assertEquals(0, click.doubleClicks);

		timed.mouseReleased(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0));
		now.addAndGet(100_000_000L);
		timed.mousePressed(new PointerEvent(30.0f, 50.0f, PointerButton.LEFT, 0));
		assertEquals(0, click.doubleClicks);
	}

	@Test
	void doubleClickMustMatchTargetAndLeftButton() {
		AtomicLong now = new AtomicLong();
		UiInputRouter timed = new UiInputRouter(windows, focus, now::get);
		ClickWidget second = window.add(new ClickWidget("second"));
		windows.layout();

		timed.mousePressed(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0));
		timed.mouseReleased(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0));
		now.addAndGet(100_000_000L);
		timed.mousePressed(new PointerEvent(20.0f, 50.0f, PointerButton.RIGHT, 0));
		assertEquals(0, click.doubleClicks);

		timed.mouseReleased(new PointerEvent(20.0f, 50.0f, PointerButton.RIGHT, 0));
		timed.mousePressed(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0));

		Rect secondBounds = second.bounds();
		timed.mouseReleased(new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0));
		now.addAndGet(100_000_000L);
		timed.mousePressed(new PointerEvent(
			secondBounds.x() + 2.0f,
			secondBounds.y() + 2.0f,
			PointerButton.LEFT,
			0
		));
		assertEquals(0, second.doubleClicks);
	}

	@Test
	void unconsumedDoubleClickFallsBackToNormalPress() {
		AtomicLong now = new AtomicLong();
		UiInputRouter timed = new UiInputRouter(windows, focus, now::get);
		click.consumeDoubleClick = false;
		PointerEvent first = new PointerEvent(20.0f, 50.0f, PointerButton.LEFT, 0);

		timed.mousePressed(first);
		timed.mouseReleased(first);
		now.addAndGet(100_000_000L);

		assertTrue(timed.mousePressed(first));
		assertEquals(1, click.doubleClicks);
		assertEquals(2, click.downs);
		assertSame(click, timed.pressedWidget());
	}
}
