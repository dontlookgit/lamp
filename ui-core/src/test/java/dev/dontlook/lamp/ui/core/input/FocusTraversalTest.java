package dev.dontlook.lamp.ui.core.input;

import dev.dontlook.lamp.ui.core.accessibility.AccessibilityAnnouncement;
import dev.dontlook.lamp.ui.core.accessibility.AccessibleRole;
import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.render.SpriteRegion;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.CollapsibleSection;
import dev.dontlook.lamp.ui.core.widget.SpriteButton;
import dev.dontlook.lamp.ui.core.widget.Widget;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.Overlay;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FocusTraversalTest {
	private static final KeyInput TAB = new KeyInput(KeyInput.KEY_TAB, 0, 0, false);
	private static final KeyInput SHIFT_TAB = new KeyInput(
		KeyInput.KEY_TAB,
		0,
		PointerEvent.SHIFT,
		false
	);
	private static final KeyInput ENTER = new KeyInput(KeyInput.KEY_ENTER, 0, 0, false);
	private static final KeyInput SPACE = new KeyInput(KeyInput.KEY_SPACE, 0, 0, false);

	private static final class FocusWidget extends Widget implements Focusable {
		int gained;
		int lost;

		private FocusWidget(String id) {
			super(id);
			accessibleRole(AccessibleRole.BUTTON);
			accessibleLabel(id);
		}

		@Override
		public Size measure(Constraints constraints) {
			return constrain(constraints, 80.0f, 24.0f);
		}

		@Override
		public void onFocusGained() {
			gained++;
		}

		@Override
		public void onFocusLost() {
			lost++;
		}

		@Override
		public boolean onKeyPressed(KeyInput event) {
			return true;
		}
	}

	private WindowManager windows;
	private FocusStack focus;
	private UiInputRouter router;
	private Window window;

	@BeforeEach
	void setUp() {
		windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));
		focus = new FocusStack();
		router = new UiInputRouter(windows, focus);
		window = new Window("window", "Window", 400.0f, 300.0f);
		windows.add(window);
	}

	@Test
	void tabTraversesVisualOrderAndWraps() {
		FocusWidget first = window.add(new FocusWidget("first"));
		FocusWidget second = window.add(new FocusWidget("second"));
		FocusWidget third = window.add(new FocusWidget("third"));
		windows.layout();
		first.arrange(Rect.of(20.0f, 120.0f, 80.0f, 24.0f));
		second.arrange(Rect.of(30.0f, 60.0f, 80.0f, 24.0f));
		third.arrange(Rect.of(10.0f, 60.0f, 80.0f, 24.0f));

		assertTrue(router.keyPressed(TAB));
		assertSame(third, focus.current());
		assertTrue(router.keyPressed(TAB));
		assertSame(second, focus.current());
		assertTrue(router.keyPressed(TAB));
		assertSame(first, focus.current());
		assertTrue(router.keyPressed(TAB));
		assertSame(third, focus.current());

		assertTrue(router.keyPressed(SHIFT_TAB));
		assertSame(first, focus.current());
		assertEquals(2, first.gained);
		assertEquals(1, first.lost);
	}

	@Test
	void tabSkipsHiddenDisabledEmptyAndClippedControls() {
		FocusWidget visible = window.add(new FocusWidget("visible"));
		FocusWidget hidden = new FocusWidget("hidden");
		hidden.visible(false);
		window.add(hidden);
		FocusWidget disabled = new FocusWidget("disabled");
		disabled.enabled(false);
		window.add(disabled);
		FocusWidget empty = window.add(new FocusWidget("empty"));
		FocusWidget clipped = window.add(new FocusWidget("clipped"));
		windows.layout();
		visible.arrange(Rect.of(20.0f, 50.0f, 80.0f, 24.0f));
		hidden.arrange(Rect.of(20.0f, 80.0f, 80.0f, 24.0f));
		disabled.arrange(Rect.of(20.0f, 110.0f, 80.0f, 24.0f));
		empty.arrange(Rect.of(20.0f, 140.0f, 0.0f, 0.0f));
		clipped.arrange(Rect.of(20.0f, 170.0f, 80.0f, 24.0f));
		clipped.setClippedBounds(Rect.ZERO);

		assertTrue(router.keyPressed(TAB));
		assertSame(visible, focus.current());
		assertTrue(router.keyPressed(TAB));
		assertSame(visible, focus.current());
		assertFalse(router.traverseFocus(false) && focus.current() != visible);
	}

	@Test
	void overlayOwnsTraversalWhileOpen() {
		FocusWidget content = new FocusWidget("content");
		window.add(content);
		FocusWidget overlayControl = new FocusWidget("overlay");
		Overlay overlay = new Overlay(
			"overlay.layer",
			window,
			overlayControl,
			Rect.of(10.0f, 10.0f, 100.0f, 30.0f)
		);
		windows.addOverlay(overlay);
		windows.layout();

		assertTrue(router.keyPressed(TAB));
		assertSame(overlayControl, focus.current());
		assertTrue(router.keyPressed(TAB));
		assertSame(overlayControl, focus.current());
	}

	@Test
	void focusAnnouncementContainsRoleNameAndDescription() {
		FocusWidget control = window.add(new FocusWidget("sound"));
		control.accessibleRole(AccessibleRole.TOGGLE_SWITCH);
		control.accessibleLabel("Mining sounds");
		control.accessibleDescription("Toggles speedmine audio");
		windows.layout();

		assertTrue(router.keyPressed(TAB));
		List<AccessibilityAnnouncement> announcements = router.accessibility().drain();
		assertEquals(1, announcements.size());
		AccessibilityAnnouncement announcement = announcements.getFirst();
		assertEquals("sound", announcement.widgetId());
		assertEquals(AccessibleRole.TOGGLE_SWITCH, announcement.role());
		assertTrue(announcement.message().contains("Mining sounds"));
		assertTrue(announcement.message().contains("Toggles speedmine audio"));
	}

	@Test
	void tabIncludesAndActivatesStandardAndSpriteButtons() {
		int[] standardActivations = {0};
		int[] spriteActivations = {0};
		Button standard = window.add(new Button("standard", "Standard")
			.onClick(() -> standardActivations[0]++));
		SpriteButton sprite = new SpriteButton(
			"sprite",
			"Sprite",
			new SpriteSkin(
				"lamp:textures/gui/widgets.png",
				new SpriteRegion(32, 32, 0, 0, 32, 32),
				Insets.all(6.0f)
			)
		);
		sprite.onClick(() -> spriteActivations[0]++);
		window.add(sprite);
		windows.layout();

		assertEquals(AccessibleRole.BUTTON, standard.accessibleRole());
		assertEquals(AccessibleRole.BUTTON, sprite.accessibleRole());
		assertTrue(router.keyPressed(TAB));
		assertSame(standard, focus.current());
		assertTrue(router.keyPressed(ENTER));
		assertEquals(1, standardActivations[0]);

		assertTrue(router.keyPressed(TAB));
		assertSame(sprite, focus.current());
		assertTrue(router.keyPressed(SPACE));
		assertEquals(1, spriteActivations[0]);
	}

	@Test
	void tabIncludesAndActivatesCollapsibleHeaders() {
		CollapsibleSection section = window.add(
			new CollapsibleSection("advanced", "Advanced", false)
		);
		windows.layout();

		assertEquals(AccessibleRole.BUTTON, section.accessibleRole());
		assertTrue(router.keyPressed(TAB));
		assertSame(section, focus.current());
		assertTrue(section.focused());
		assertTrue(router.keyPressed(SPACE));
		assertTrue(section.expanded());
		assertTrue(router.keyPressed(ENTER));
		assertFalse(section.expanded());
	}

	@Test
	void disabledButtonsAreNeitherTraversedNorActivated() {
		int[] activations = {0};
		Button disabled = window.add(new Button("disabled-button", "Disabled")
			.onClick(() -> activations[0]++));
		disabled.enabled(false);
		windows.layout();

		assertFalse(router.keyPressed(TAB));
		assertFalse(disabled.onKeyPressed(ENTER));
		assertEquals(0, activations[0]);
	}
}
