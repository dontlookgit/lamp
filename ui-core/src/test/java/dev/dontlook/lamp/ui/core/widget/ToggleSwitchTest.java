package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.headless.HeadlessDriver;
import dev.dontlook.lamp.ui.core.input.FocusStack;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.input.UiInputRouter;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToggleSwitchTest {
	@Test
	void pointerAndKeyboardToggleWithFocus() {
		WindowManager windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 320.0f, 240.0f));
		FocusStack focus = new FocusStack();
		UiInputRouter router = new UiInputRouter(windows, focus);

		Window window = new Window("settings", "Settings", 240.0f, 160.0f);
		ToggleSwitch toggle = window.add(new ToggleSwitch("enabled", "Enabled"));
		windows.add(window);
		windows.layout();

		List<Boolean> changes = new ArrayList<>();
		toggle.onChanged(changes::add);
		Rect bounds = toggle.bounds();
		float x = bounds.x() + 4.0f;
		float y = bounds.y() + 4.0f;

		assertTrue(router.mousePressed(new PointerEvent(x, y, PointerButton.LEFT, 0)));
		assertTrue(toggle.pressed());
		assertTrue(focus.current() == toggle);
		assertTrue(toggle.focused());
		assertFalse(toggle.value());

		assertTrue(router.mouseReleased(new PointerEvent(x, y, PointerButton.LEFT, 0)));
		assertTrue(toggle.value());
		assertFalse(toggle.pressed());
		assertEquals(List.of(true), changes);

		assertTrue(router.keyPressed(new KeyInput(KeyInput.KEY_SPACE, 57, 0, false)));
		assertFalse(toggle.value());
		assertTrue(router.keyPressed(new KeyInput(KeyInput.KEY_ENTER, 28, 0, false)));
		assertTrue(toggle.value());
		assertEquals(List.of(true, false, true), changes);
	}

	@Test
	void releaseOutsideCancelsAndRepeatKeysAreIgnored() {
		ToggleSwitch toggle = new ToggleSwitch("toggle", "Toggle");
		toggle.arrange(Rect.of(10.0f, 20.0f, 120.0f, 24.0f));
		List<Boolean> changes = new ArrayList<>();
		toggle.onChanged(changes::add);

		assertTrue(toggle.onPointerDown(new PointerEvent(20.0f, 24.0f, PointerButton.LEFT, 0)));
		assertTrue(toggle.onPointerUp(new PointerEvent(200.0f, 100.0f, PointerButton.LEFT, 0)));
		assertFalse(toggle.value());
		assertTrue(changes.isEmpty());

		assertFalse(toggle.onKeyPressed(new KeyInput(KeyInput.KEY_SPACE, 57, 0, true)));
		assertFalse(toggle.value());

		toggle.enabled(false);
		assertFalse(toggle.toggle());
		assertFalse(toggle.onPointerDown(new PointerEvent(20.0f, 24.0f, PointerButton.LEFT, 0)));
	}

	@Test
	void disabledToggleDoesNotCapturePointerOrFocus() {
		WindowManager windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 320.0f, 240.0f));
		FocusStack focus = new FocusStack();
		UiInputRouter router = new UiInputRouter(windows, focus);
		Window window = new Window("settings", "Settings", 240.0f, 160.0f);
		ToggleSwitch toggle = window.add(new ToggleSwitch("disabled", "Disabled"));
		toggle.enabled(false);
		windows.add(window);
		windows.layout();

		Rect bounds = toggle.bounds();
		assertTrue(router.mousePressed(new PointerEvent(
			bounds.x() + 4.0f,
			bounds.y() + 4.0f,
			PointerButton.LEFT,
			0
		)));
		assertFalse(toggle.pressed());
		assertTrue(focus.current() == null);
		assertFalse(toggle.value());
	}

	@Test
	void animatesTowardRequestedStateAndSnapsAtEnd() {
		ToggleSwitch toggle = new ToggleSwitch("toggle", "Toggle").trackSize(40.0f, 20.0f);
		toggle.arrange(Rect.of(0.0f, 0.0f, 160.0f, 20.0f));

		assertEquals(0.0f, toggle.knobProgress(), 0.001f);
		toggle.value(true);
		assertTrue(toggle.knobProgress() >= 0.0f && toggle.knobProgress() < 1.0f);

		toggle.update(0.08f);
		float halfway = toggle.knobProgress();
		assertTrue(halfway > 0.0f && halfway < 1.0f);
		toggle.update(1.0f);
		assertEquals(1.0f, toggle.knobProgress(), 0.001f);

		Rect track = toggle.trackBounds();
		Rect knob = toggle.knobBounds();
		assertEquals(track.right() - 2.0f, knob.right(), 0.001f);
	}

	@Test
	void laysOutLabelAndRightAlignedTrack() {
		ToggleSwitch toggle = new ToggleSwitch("toggle", "World ESP")
			.fontSize(11.0f)
			.trackSize(36.0f, 18.0f);
		Size measured = toggle.measure(Constraints.loose(300.0f, 100.0f));
		assertTrue(measured.width() > 36.0f);
		assertEquals(18.0f, measured.height(), 0.001f);

		toggle.arrange(Rect.of(10.0f, 20.0f, 180.0f, 28.0f));
		Rect track = toggle.trackBounds();
		assertEquals(190.0f, track.right(), 0.001f);
		assertEquals(25.0f, track.y(), 0.001f);
		assertEquals(36.0f, track.width(), 0.001f);
	}

	@Test
	void headlessClockUpdatesNestedToggleAnimations() {
		HeadlessDriver driver = new HeadlessDriver(400.0f, 300.0f);
		Window window = new Window("win", "Window", 240.0f, 180.0f);
		ToggleSwitch toggle = window.add(new ToggleSwitch("toggle", "Toggle"));
		driver.addWindow(window);
		driver.refresh();

		toggle.value(true);
		driver.advanceTime(80.0f);
		assertTrue(toggle.knobProgress() > 0.0f && toggle.knobProgress() < 1.0f);

		driver.advanceTime(500.0f);
		assertEquals(1.0f, toggle.knobProgress(), 0.001f);
	}
}
