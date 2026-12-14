package dev.dontlook.lamp.ui.core.input;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.VStack;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.Overlay;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OverlayRouterTest {
	private WindowManager windows;
	private FocusStack focus;
	private UiInputRouter router;
	private Window window;
	private Button underlyingButton;

	@BeforeEach
	void setUp() {
		windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));
		focus = new FocusStack();
		router = new UiInputRouter(windows, focus);

		window = new Window("main", "Main", 360.0f, 280.0f);
		underlyingButton = window.add(new Button("underlying", "Underlying"));
		windows.add(window);
		windows.layout();
	}

	@Test
	void overlayContentRoutesAboveWindowAndActivates() {
		AtomicInteger clicks = new AtomicInteger();
		Overlay overlay = overlay("menu", Rect.of(80.0f, 80.0f, 180.0f, 90.0f), clicks);
		windows.addOverlay(overlay);
		windows.layout();

		Button button = (Button) ((VStack) overlay.content()).children().getFirst();
		click(centerX(button.bounds()), centerY(button.bounds()));
		assertEquals(1, clicks.get());
		assertEquals(1, windows.allOverlays().size());
	}

	@Test
	void outsideClickClosesTopOverlayAndIsConsumedBeforeWindow() {
		AtomicInteger overlayClicks = new AtomicInteger();
		AtomicInteger underlyingClicks = new AtomicInteger();
		underlyingButton.onClick(underlyingClicks::incrementAndGet);

		Overlay overlay = overlay("menu", Rect.of(80.0f, 80.0f, 180.0f, 90.0f), overlayClicks);
		windows.addOverlay(overlay);
		windows.layout();

		assertTrue(router.mousePressed(new PointerEvent(
			centerX(underlyingButton.bounds()),
			centerY(underlyingButton.bounds()),
			PointerButton.LEFT,
			0
		)));
		assertTrue(router.mouseReleased(new PointerEvent(
			centerX(underlyingButton.bounds()),
			centerY(underlyingButton.bounds()),
			PointerButton.LEFT,
			0
		)));

		assertEquals(0, underlyingClicks.get());
		assertTrue(windows.allOverlays().isEmpty());
		assertFalse(overlay.open());
	}

	@Test
	void multipleOverlaysCloseInTopToBottomOrder() {
		AtomicInteger clicks = new AtomicInteger();
		Overlay lower = overlay("lower", Rect.of(50.0f, 50.0f, 220.0f, 160.0f), clicks);
		Overlay upper = overlay("upper", Rect.of(90.0f, 70.0f, 120.0f, 70.0f), clicks);
		windows.addOverlay(lower);
		windows.addOverlay(upper);
		windows.layout();
		assertSame(upper, windows.topOverlay());

		click(500.0f, 350.0f);
		assertEquals(1, windows.allOverlays().size());
		assertSame(lower, windows.topOverlay());
		assertFalse(upper.open());
		assertTrue(lower.open());

		click(500.0f, 350.0f);
		assertTrue(windows.allOverlays().isEmpty());
	}

	@Test
	void escapeAndOwnerRemovalCloseOverlaysAndFocus() {
		Overlay overlay = overlay("menu", Rect.of(80.0f, 80.0f, 180.0f, 90.0f), new AtomicInteger());
		windows.addOverlay(overlay);
		windows.layout();

		assertTrue(router.keyPressed(new KeyInput(KeyInput.KEY_ESCAPE, 256, 0, false)));
		assertTrue(windows.allOverlays().isEmpty());
		assertFalse(overlay.open());

		Overlay second = overlay("second", Rect.of(80.0f, 80.0f, 180.0f, 90.0f), new AtomicInteger());
		windows.addOverlay(second);
		windows.remove(window);
		assertTrue(windows.allOverlays().isEmpty());
		assertFalse(second.open());
	}

	private Overlay overlay(String id, Rect bounds, AtomicInteger clicks) {
		VStack content = new VStack(id + ".content");
		content.add(new Button(id + ".action", "Select").onClick(clicks::incrementAndGet));
		return new Overlay(id, window, content, bounds);
	}

	private void click(float x, float y) {
		PointerEvent event = new PointerEvent(x, y, PointerButton.LEFT, 0);
		router.mousePressed(event);
		router.mouseReleased(event);
	}

	private static float centerX(Rect rect) {
		return rect.x() + rect.width() * 0.5f;
	}

	private static float centerY(Rect rect) {
		return rect.y() + rect.height() * 0.5f;
	}
}
