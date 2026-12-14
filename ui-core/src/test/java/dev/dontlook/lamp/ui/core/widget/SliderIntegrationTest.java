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

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SliderIntegrationTest {
	private final AtomicLong clock = new AtomicLong();
	private WindowManager windows;
	private FocusStack focus;
	private UiInputRouter router;
	private Slider slider;

	@BeforeEach
	void setUp() {
		windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 360.0f, 240.0f));
		focus = new FocusStack();
		router = new UiInputRouter(windows, focus, clock::get);

		Window window = new Window("settings", "Settings", 300.0f, 180.0f);
		slider = window.add(new Slider("volume", "Volume", 0, 100, 5, 50));
		windows.add(window);
		windows.layout();
	}

	@Test
	void ctrlClickRoutesFocusAndNumericEntryThroughRouter() {
		Rect bounds = slider.bounds();
		PointerEvent press = new PointerEvent(
			bounds.x() + 4.0f,
			bounds.y() + 4.0f,
			PointerButton.LEFT,
			PointerEvent.CONTROL
		);

		assertTrue(router.mousePressed(press));
		assertTrue(slider.editing());
		assertFalse(slider.dragging());
		assertSame(slider, focus.current());
		router.mouseReleased(press);

		assertTrue(router.charTyped('2'));
		assertTrue(router.charTyped('5'));
		assertTrue(router.keyPressed(new KeyInput(KeyInput.KEY_ENTER, 28, 0, false)));
		assertEquals(25.0f, slider.value(), 0.001f);
	}

	@Test
	void routedDoubleClickEntersEditWithoutCapturingDrag() {
		Rect bounds = slider.bounds();
		float x = bounds.x() + bounds.width() * 0.4f;
		float y = bounds.y() + 4.0f;
		PointerEvent first = new PointerEvent(x, y, PointerButton.LEFT, 0);

		router.mousePressed(first);
		router.mouseReleased(first);
		assertTrue(router.mousePressed(first));

		assertTrue(slider.editing());
		assertNull(router.pressedWidget());
		assertSame(slider, focus.current());
	}

	@Test
	void dragCaptureKeepsTrackingOutsideBounds() {
		Rect bounds = slider.bounds();
		float startX = bounds.x() + bounds.width() * 0.2f;
		float y = bounds.y() + 4.0f;
		PointerEvent start = new PointerEvent(startX, y, PointerButton.LEFT, 0);

		assertTrue(router.mousePressed(start));
		assertSame(slider, router.pressedWidget());
		assertTrue(slider.dragging());

		assertTrue(router.mouseDragged(new PointerEvent(600.0f, y, PointerButton.LEFT, 0)));
		assertEquals(100.0f, slider.value(), 0.001f);
		assertTrue(router.mouseReleased(new PointerEvent(600.0f, y, PointerButton.LEFT, 0)));
		assertFalse(slider.dragging());
		assertNull(router.pressedWidget());
	}
}
