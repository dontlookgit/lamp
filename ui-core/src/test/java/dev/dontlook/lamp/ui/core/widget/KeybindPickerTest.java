package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeybindPickerTest {
	@Test
	void capturesKeyboardAndMouseBindings() {
		KeybindPicker picker = new KeybindPicker("key", "Toggle");
		picker.arrange(Rect.of(0.0f, 0.0f, 200.0f, 28.0f));
		List<KeybindPicker.Binding> changes = new ArrayList<>();
		picker.onChanged(changes::add);

		assertTrue(picker.onKeyPressed(key(KeyInput.KEY_ENTER)));
		assertTrue(picker.capturing());
		assertTrue(picker.onKeyPressed(key(KeyInput.KEY_RIGHT)));
		assertEquals(KeybindPicker.Type.KEY, picker.binding().type());
		assertEquals("Right", picker.binding().displayName());

		assertTrue(picker.onPointerDown(new PointerEvent(10.0f, 10.0f, PointerButton.LEFT, 0)));
		assertTrue(picker.capturing());
		assertTrue(picker.onPointerDown(new PointerEvent(10.0f, 10.0f, PointerButton.RIGHT, 0)));
		assertEquals("Right Mouse", picker.binding().displayName());
		assertEquals(2, changes.size());
	}

	@Test
	void escapeCancelsAndClearNotifies() {
		KeybindPicker picker = new KeybindPicker(
			"key", "Use", new KeybindPicker.Binding(KeybindPicker.Type.KEY, KeyInput.KEY_C)
		);
		List<KeybindPicker.Binding> changes = new ArrayList<>();
		picker.onChanged(changes::add);

		assertTrue(picker.beginCapture());
		assertTrue(picker.onKeyPressed(key(KeyInput.KEY_ESCAPE)));
		assertFalse(picker.capturing());
		assertEquals("C", picker.binding().displayName());
		assertTrue(changes.isEmpty());

		assertTrue(picker.clear());
		assertEquals(KeybindPicker.Type.UNBOUND, picker.binding().type());
		assertEquals(List.of(KeybindPicker.Binding.unbound()), changes);
		assertFalse(picker.clear());
	}

	@Test
	void disabledPickerIgnoresInputAndFocusLossCancelsCapture() {
		KeybindPicker picker = new KeybindPicker("key", "Use");
		picker.onFocusGained();
		assertTrue(picker.beginCapture());
		picker.onFocusLost();
		assertFalse(picker.focused());
		assertFalse(picker.capturing());

		picker.enabled(false);
		assertFalse(picker.beginCapture());
		assertFalse(picker.onPointerDown(new PointerEvent(
			10.0f, 10.0f, PointerButton.LEFT, 0
		)));
		assertFalse(picker.onKeyPressed(key(KeyInput.KEY_SPACE)));
	}

	@Test
	void displayTextShowsCaptureAndFriendlyNames() {
		KeybindPicker picker = new KeybindPicker("key", "Sprint");
		assertEquals("Sprint: Unbound", picker.displayText());
		picker.beginCapture();
		assertEquals("Sprint: Press a key...", picker.displayText());
		picker.bind(new KeybindPicker.Binding(KeybindPicker.Type.KEY, 344));
		assertEquals("Sprint: Right Shift", picker.displayText());
	}

	private static KeyInput key(int code) {
		return new KeyInput(code, 0, 0, false);
	}
}
