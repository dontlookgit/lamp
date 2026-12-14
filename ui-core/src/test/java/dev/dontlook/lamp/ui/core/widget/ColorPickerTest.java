package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.ColorUtil;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColorPickerTest {
	private WindowManager windows;
	private Window window;
	private ColorPicker picker;

	@BeforeEach
	void setUp() {
		windows = new WindowManager();
		windows.setViewport(Rect.of(0.0f, 0.0f, 700.0f, 500.0f));
		window = new Window("colors", "Colors", 320.0f, 260.0f);
		picker = window.add(new ColorPicker("accent", 0xFF3B6CF6).manager(windows));
		windows.add(window);
		windows.layout();
	}

	@Test
	void planeHueAndAlphaUpdatesColorAndCallback() {
		List<Integer> changes = new ArrayList<>();
		picker.onChanged(changes::add);
		assertTrue(picker.openFromParent(windows));
		assertTrue(picker.open());
		assertNotNull(windows.topOverlay());

		Rect plane = picker.planeBounds();
		assertTrue(picker.updateFromPopup(plane.right(), plane.y(), ColorPicker.DragArea.PLANE));
		assertEquals(1.0f, picker.saturation(), 0.001f);
		assertEquals(1.0f, picker.valueComponent(), 0.001f);

		Rect hue = picker.hueBarBounds();
		assertTrue(picker.updateFromPopup(hue.x(), hue.y(), ColorPicker.DragArea.HUE));
		assertEquals(0.0f, picker.hue(), 0.001f);

		Rect alpha = picker.alphaBarBounds();
		assertTrue(picker.updateFromPopup(alpha.x() + alpha.width() * 0.5f, alpha.y(),
			ColorPicker.DragArea.ALPHA));
		assertEquals(128, ColorUtil.alpha(picker.color()));
		assertEquals(3, changes.size());
	}

	@Test
	void popupPointerDownOpensAndDragTracksOutsidePlaneBounds() {
		Rect swatch = picker.bounds();
		PointerEvent open = new PointerEvent(
			swatch.x() + 4.0f, swatch.y() + 4.0f, PointerButton.LEFT, 0
		);
		assertTrue(picker.onPointerDown(open));
		assertTrue(picker.open());
		windows.layout();

		ColorPicker.Popup popup = picker.popup();
		Rect plane = picker.planeBounds();
		PointerEvent down = new PointerEvent(
			plane.x() + plane.width() * 0.2f,
			plane.y() + plane.height() * 0.8f,
			PointerButton.LEFT,
			0
		);
		assertTrue(popup.onPointerDown(down));
		assertEquals(ColorPicker.DragArea.PLANE, popup.dragArea());
		assertTrue(popup.onPointerDrag(new PointerEvent(900.0f, -20.0f, PointerButton.LEFT, 0)));
		assertEquals(1.0f, picker.saturation(), 0.001f);
		assertEquals(1.0f, picker.valueComponent(), 0.001f);
		assertTrue(popup.onPointerUp(new PointerEvent(900.0f, -20.0f, PointerButton.LEFT, 0)));
	}

	@Test
	void hexEntryCommitsRgbaAndEscapeCancels() {
		assertTrue(picker.openFromParent(windows));
		windows.layout();
		assertTrue(picker.editHex());
		ColorPicker.Popup popup = picker.popup();
		for (int i = 0; i < 8; i++) {
			assertTrue(popup.onKeyPressed(new KeyInput(KeyInput.KEY_BACKSPACE, 0, 0, false)));
		}
		for (char character : "80FF33CC".toCharArray()) {
			assertTrue(popup.onCharTyped(character));
		}
		assertTrue(popup.onKeyPressed(new KeyInput(KeyInput.KEY_ENTER, 0, 0, false)));
		assertFalse(picker.hexEditing());
		assertEquals(0x80FF33CC, picker.color());

		assertTrue(picker.editHex());
		assertTrue(popup.onKeyPressed(new KeyInput(KeyInput.KEY_ESCAPE, 0, 0, false)));
		assertFalse(picker.hexEditing());
		assertEquals(0x80FF33CC, picker.color());
	}

	@Test
	void invalidHexStaysOpenAndOutsideCloseDropsPopup() {
		assertTrue(picker.openFromParent(windows));
		assertTrue(picker.editHex());
		ColorPicker.Popup popup = picker.popup();
		for (int i = 0; i < 8; i++) {
			popup.onKeyPressed(new KeyInput(KeyInput.KEY_BACKSPACE, 0, 0, false));
		}
		assertTrue(popup.onCharTyped('1'));
		assertTrue(popup.onCharTyped('2'));
		assertTrue(popup.onKeyPressed(new KeyInput(KeyInput.KEY_ENTER, 0, 0, false)));
		assertFalse(picker.hexEditing());
		assertEquals(0xFF3B6CF6, picker.color());

		picker.close();
		assertFalse(picker.open());
		assertTrue(windows.allOverlays().isEmpty());
	}

	@Test
	void rejectsInvalidColorsAndProducesPureHueSwatches() {
		ColorPicker other = new ColorPicker("other", 0x00000000);
		assertEquals(0.0f, other.alpha(), 0.001f);
		assertEquals(0xFFFF0000, ColorPicker.pureHue(0.0f, 255));
		assertEquals(0xFF00FF00, ColorPicker.pureHue(1.0f / 3.0f, 255));
		assertEquals(0xFF0000FF, ColorPicker.pureHue(2.0f / 3.0f, 255));
	}
}
