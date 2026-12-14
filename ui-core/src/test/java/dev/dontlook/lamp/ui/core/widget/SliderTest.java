package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SliderTest {
	@Test
	void quantizesProgrammaticValuesAndFiresOnlyForUserGestures() {
		Slider slider = new Slider("value", "Value", 0.0f, 10.0f, 0.25f, 5.1f);
		List<Float> changes = new ArrayList<>();
		slider.onChanged(changes::add);
		slider.arrange(Rect.of(10.0f, 20.0f, 200.0f, 36.0f));

		assertEquals(5.0f, slider.value(), 0.0001f);
		slider.value(3.37f);
		assertEquals(3.25f, slider.value(), 0.0001f);
		assertTrue(changes.isEmpty());

		float y = slider.bounds().y() + 8.0f;
		assertTrue(slider.onPointerDown(new PointerEvent(62.5f, y, PointerButton.LEFT, 0)));
		assertEquals(2.5f, slider.value(), 0.0001f);
		assertTrue(slider.dragging());

		assertTrue(slider.onPointerDrag(new PointerEvent(400.0f, y, PointerButton.LEFT, 0)));
		assertEquals(10.0f, slider.value(), 0.0001f);
		assertTrue(slider.onPointerDrag(new PointerEvent(420.0f, y, PointerButton.LEFT, 0)));
		assertTrue(slider.onPointerUp(new PointerEvent(420.0f, y, PointerButton.LEFT, 0)));
		assertFalse(slider.dragging());

		assertEquals(List.of(2.5f, 10.0f), changes);
	}

	@Test
	void integerSliderSnapsToStep() {
		Slider slider = new Slider("count", "Count", 0, 100, 5, 10);
		slider.arrange(Rect.of(0.0f, 0.0f, 200.0f, 36.0f));

		float trackX = slider.trackBounds().x();
		float trackWidth = slider.trackBounds().width();
		float pointerX = trackX + trackWidth * 0.34f;
		slider.onPointerDown(new PointerEvent(pointerX, 20.0f, PointerButton.LEFT, 0));

		assertEquals(35, slider.intValue());
		assertEquals("35", slider.formattedValue());
	}

	@Test
	void ctrlClickEditsAndCommitsNumericValue() {
		Slider slider = new Slider("ratio", "Ratio", 0.0f, 10.0f, 0.1f, 2.3f);
		slider.arrange(Rect.of(0.0f, 0.0f, 200.0f, 36.0f));
		List<Float> changes = new ArrayList<>();
		slider.onChanged(changes::add);

		assertTrue(slider.onPointerDown(new PointerEvent(
			20.0f, 20.0f, PointerButton.LEFT, PointerEvent.CONTROL
		)));
		assertTrue(slider.editing());
		assertFalse(slider.dragging());
		assertEquals("2.3", slider.editText());

		assertTrue(slider.onCharTyped('7'));
		assertTrue(slider.onCharTyped('.'));
		assertTrue(slider.onCharTyped('5'));
		assertEquals("7.5", slider.editText());
		assertTrue(slider.onKeyPressed(new KeyInput(KeyInput.KEY_ENTER, 28, 0, false)));

		assertFalse(slider.editing());
		assertEquals(7.5f, slider.value(), 0.0001f);
		assertEquals(List.of(7.5f), changes);
	}

	@Test
	void escapeCancelsAndInvalidEntryStaysInEditMode() {
		Slider slider = new Slider("ratio", "Ratio", 0.0f, 10.0f, 0.1f, 2.3f);
		slider.arrange(Rect.of(0.0f, 0.0f, 200.0f, 36.0f));

		assertTrue(slider.beginNumericInput());
		slider.onCharTyped('-');
		assertFalse(slider.commitNumericInput());
		assertTrue(slider.editing());
		assertEquals(2.3f, slider.value(), 0.0001f);

		assertTrue(slider.onKeyPressed(new KeyInput(KeyInput.KEY_ESCAPE, 256, 0, false)));
		assertFalse(slider.editing());
		assertEquals(2.3f, slider.value(), 0.0001f);
	}

	@Test
	void focusLossCommitsValidEntryAndBackspaceUsesCurrentSelectionState() {
		Slider slider = new Slider("ratio", "Ratio", 0.0f, 10.0f, 0.1f, 2.3f);
		slider.onFocusGained();
		assertTrue(slider.focused());
		assertTrue(slider.beginNumericInput());

		assertTrue(slider.onCharTyped('4'));
		assertTrue(slider.onCharTyped('2'));
		assertTrue(slider.onKeyPressed(new KeyInput(KeyInput.KEY_BACKSPACE, 259, 0, false)));
		assertEquals("4", slider.editText());
		slider.onFocusLost();

		assertFalse(slider.focused());
		assertFalse(slider.editing());
		assertEquals(4.0f, slider.value(), 0.0001f);
	}

	@Test
	void doubleClickAndGeometryExposeRendererState() {
		Slider slider = new Slider("value", "Value", 0.0f, 10.0f, 1.0f, 0.0f);
		slider.arrange(Rect.of(10.0f, 20.0f, 200.0f, 36.0f));

		assertTrue(slider.onDoubleClick(new PointerEvent(30.0f, 30.0f, PointerButton.LEFT, 0)));
		assertTrue(slider.editing());
		slider.cancelNumericInput();

		Rect track = slider.trackBounds();
		assertEquals(10.0f, slider.knobBounds().x(), 0.001f);
		assertEquals(0.0f, slider.fillBounds().width(), 0.001f);

		slider.value(10.0f);
		assertEquals(210.0f, slider.knobBounds().right(), 0.001f);
		assertEquals(track.width(), slider.fillBounds().width(), 0.001f);
		assertEquals(1.0f, slider.progress(), 0.001f);
	}

	@Test
	void supportsFormattingCustomLabelsAndMeasurement() {
		Slider slider = new Slider("ratio", "Ratio", 0.0f, 1.0f, 0.05f, 0.2f)
			.format(value -> Math.round(value * 100.0f) + "%");

		assertEquals("20%", slider.formattedValue());
		assertEquals("Ratio: 20%", slider.displayText());
		assertTrue(slider.beginNumericInput());
		assertEquals("0.20", slider.editText());
		slider.cancelNumericInput();

		Size measured = slider.measure(Constraints.loose(300.0f, 100.0f));
		assertTrue(measured.width() >= 160.0f);
		assertTrue(measured.height() >= 14.0f);
	}

	@Test
	void rejectsInvalidRangesAndDisabledSliderIgnoresInput() {
		assertThrows(IllegalArgumentException.class,
			() -> new Slider("bad", "Bad", 10.0f, 0.0f, 1.0f, 5.0f));
		assertThrows(IllegalArgumentException.class,
			() -> new Slider("bad-step", "Bad", 0.0f, 10.0f, 0.0f, 5.0f));

		Slider slider = new Slider("value", "Value", 0.0f, 10.0f, 1.0f, 5.0f);
		slider.arrange(Rect.of(0.0f, 0.0f, 160.0f, 36.0f));
		slider.enabled(false);

		assertFalse(slider.onPointerDown(new PointerEvent(20.0f, 20.0f, PointerButton.LEFT, 0)));
		assertFalse(slider.onDoubleClick(new PointerEvent(20.0f, 20.0f, PointerButton.LEFT, 0)));
		assertFalse(slider.beginNumericInput());
		assertFalse(slider.editing());
		assertEquals(5.0f, slider.value(), 0.0001f);
	}
}
