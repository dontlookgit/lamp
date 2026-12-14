package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.input.PreeditEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextInputTest {
	private static final KeyInput LEFT = key(KeyInput.KEY_LEFT, 0);
	private static final KeyInput RIGHT = key(KeyInput.KEY_RIGHT, 0);
	private static final KeyInput HOME = key(KeyInput.KEY_HOME, 0);
	private static final KeyInput END = key(KeyInput.KEY_END, 0);
	private static final KeyInput BACKSPACE = key(KeyInput.KEY_BACKSPACE, 0);
	private static final KeyInput DELETE = key(KeyInput.KEY_DELETE, 0);

	@Test
	void insertionFilteringMaxLengthAndCallbacks() {
		TextInput input = new TextInput("name")
			.filter(value -> Character.isLetterOrDigit(value) || value == '_')
			.maxLength(5);
		List<String> changes = new ArrayList<>();
		input.onChanged(changes::add);
		input.onFocusGained();

		assertTrue(input.onCharTyped('A'));
		assertTrue(input.onCharTyped('b'));
		assertFalse(input.onCharTyped(' '));
		assertTrue(input.onCharTyped('_'));
		assertTrue(input.onCharTyped('1'));
		assertTrue(input.onCharTyped('2'));
		assertFalse(input.onCharTyped('3'));
		assertFalse(input.onCharTyped('\n'));

		assertEquals("Ab_12", input.value());
		assertEquals(List.of("A", "Ab", "Ab_", "Ab_1", "Ab_12"), changes);
		assertEquals("Ab_12", input.displayText());
	}

	@Test
	void homeShiftSelectionAndReplacementUseCaretCorrectly() {
		TextInput input = focused("hello");

		assertTrue(input.onKeyPressed(HOME));
		assertTrue(input.onKeyPressed(key(KeyInput.KEY_RIGHT, PointerEvent.SHIFT)));
		assertTrue(input.onKeyPressed(key(KeyInput.KEY_RIGHT, PointerEvent.SHIFT)));
		assertEquals(0, input.selectionStart());
		assertEquals(2, input.selectionEnd());
		assertEquals("he", input.selectedText());

		assertTrue(input.onCharTyped('X'));
		assertEquals("Xllo", input.text());
		assertEquals(1, input.caretIndex());
		assertFalse(input.hasSelection());
	}

	@Test
	void arrowsCollapseSelectionAndDeleteBothDirections() {
		TextInput input = focused("hello");
		input.onKeyPressed(HOME);
		input.onKeyPressed(key(KeyInput.KEY_RIGHT, PointerEvent.SHIFT));
		input.onKeyPressed(key(KeyInput.KEY_RIGHT, PointerEvent.SHIFT));
		input.onKeyPressed(key(KeyInput.KEY_RIGHT, PointerEvent.SHIFT));

		assertTrue(input.onKeyPressed(LEFT));
		assertEquals(0, input.caretIndex());
		assertFalse(input.hasSelection());

		input.onKeyPressed(key(KeyInput.KEY_RIGHT, PointerEvent.SHIFT));
		input.onKeyPressed(key(KeyInput.KEY_RIGHT, PointerEvent.SHIFT));
		assertTrue(input.onKeyPressed(RIGHT));
		assertEquals(2, input.caretIndex());
		assertFalse(input.hasSelection());

		assertTrue(input.onKeyPressed(BACKSPACE));
		assertEquals("hllo", input.text());
		assertTrue(input.onKeyPressed(DELETE));
		assertEquals("hlo", input.text());
	}

	@Test
	void copyCutPasteAndSelectAllUseInjectedClipboard() {
		TestClipboard clipboard = new TestClipboard();
		TextInput input = focused("hello").clipboard(clipboard);

		assertTrue(input.onKeyPressed(key(KeyInput.KEY_A, PointerEvent.CONTROL)));
		assertTrue(input.onKeyPressed(key(KeyInput.KEY_C, PointerEvent.CONTROL)));
		assertEquals("hello", clipboard.value);

		assertTrue(input.onKeyPressed(key(KeyInput.KEY_X, PointerEvent.CONTROL)));
		assertEquals("", input.text());
		assertEquals("hello", clipboard.value);

		clipboard.value = " world ";
		assertTrue(input.onKeyPressed(key(KeyInput.KEY_V, PointerEvent.CONTROL)));
		assertEquals(" world ", input.text());
		assertEquals(7, input.caretIndex());
	}

	@Test
	void maxLengthAppliesToPasteAndProgrammaticText() {
		TestClipboard clipboard = new TestClipboard();
		clipboard.value = "abcdef";
		TextInput input = focused("xy").maxLength(4).clipboard(clipboard);

		input.selectAll();
		assertTrue(input.onKeyPressed(key(KeyInput.KEY_V, PointerEvent.CONTROL)));
		assertEquals("abcd", input.text());

		input.text("123456");
		assertEquals("1234", input.text());
		assertEquals(4, input.caretIndex());
		assertThrows(IllegalArgumentException.class, () -> input.maxLength(-1));
	}

	@Test
	void longValuesScrollHorizontallyToKeepCaretVisible() {
		TextInput input = focused("abcdefghijklmnopqrstuvwxyz");
		input.arrange(Rect.of(0.0f, 0.0f, 70.0f, 24.0f));

		input.onKeyPressed(HOME);
		assertEquals(0.0f, input.scrollOffset(), 0.001f);

		input.onKeyPressed(END);
		assertTrue(input.scrollOffset() > 0.0f);
		assertTrue(input.caretX() <= input.textBounds().right() + 0.001f);

		input.onKeyPressed(HOME);
		assertEquals(0.0f, input.scrollOffset(), 0.001f);
	}

	@Test
	void pointerDoubleClickSelectsWordAndDragExtendsSelection() {
		TextInput input = new TextInput("query", "hello world");
		input.setHovered(true);
		input.arrange(Rect.of(10.0f, 20.0f, 200.0f, 24.0f));
		float wordX = input.textBounds().x()
			+ dev.dontlook.lamp.ui.core.text.TextMetrics.APPROXIMATE.width("hello w", input.fontSize());

		assertTrue(input.setHovered(true).onDoubleClick(
			new PointerEvent(wordX, 30.0f, PointerButton.LEFT, 0)
		));
		assertEquals("world", input.selectedText());
		assertTrue(input.hovered());

		TextInput drag = new TextInput("drag", "abcdef");
		drag.arrange(Rect.of(0.0f, 0.0f, 200.0f, 24.0f));
		float start = drag.textBounds().x();
		float end = drag.textBounds().x()
			+ dev.dontlook.lamp.ui.core.text.TextMetrics.APPROXIMATE.width("abc", drag.fontSize());
		assertTrue(drag.onPointerDown(new PointerEvent(start, 10.0f, PointerButton.LEFT, 0)));
		assertTrue(drag.onPointerDrag(new PointerEvent(end, 10.0f, PointerButton.LEFT, 0)));
		assertTrue(drag.onPointerUp(new PointerEvent(end, 10.0f, PointerButton.LEFT, 0)));
		assertEquals("abc", drag.selectedText());
	}

	@Test
	void codePointMovementDoesNotSplitSurrogatePairs() {
		TextInput input = focused("A\uD83D\uDE00B");

		assertTrue(input.onKeyPressed(BACKSPACE));
		assertEquals("A\uD83D\uDE00", input.text());
		assertTrue(input.onKeyPressed(BACKSPACE));
		assertEquals("A", input.text());
		assertEquals(1, input.caretIndex());
	}

	@Test
	void supplementaryCodePointsCountAsOneCharacterForMaxLength() {
		TextInput input = focused("").maxLength(1);

		assertTrue(input.onCodePointTyped(0x1F600));
		assertFalse(input.onCodePointTyped(0x1F601));
		assertEquals("\uD83D\uDE00", input.text());
		assertEquals(2, input.caretIndex());
	}

	@Test
	void rtlCaretAndPointerSelectionUseVisualOrder() {
		TextInput input = focused("\u05D0\u05D1");
		float logicalEndX = input.caretX();
		input.onKeyPressed(HOME);
		float logicalStartX = input.caretX();
		assertTrue(logicalStartX > logicalEndX);

		input.onKeyPressed(LEFT);
		assertEquals(1, input.caretIndex());
		input.onKeyPressed(RIGHT);
		assertEquals(0, input.caretIndex());

		float left = input.textBounds().x() + 1.0f;
		assertTrue(input.onPointerDown(new PointerEvent(left, 10.0f, PointerButton.LEFT, 0)));
		assertEquals(2, input.caretIndex());
	}

	@Test
	void deletionKeepsCombiningSequencesTogether() {
		TextInput input = focused("A\u0301B");

		assertTrue(input.onKeyPressed(BACKSPACE));
		assertEquals("A\u0301", input.text());
		assertTrue(input.onKeyPressed(BACKSPACE));
		assertEquals("", input.text());
		assertEquals(0, input.caretIndex());
	}

	@Test
	void preeditStaysTransientUntilCommit() {
		TextInput input = focused("ab");
		input.onKeyPressed(HOME);
		input.onKeyPressed(key(KeyInput.KEY_RIGHT, PointerEvent.SHIFT));

		assertTrue(input.onPreeditChanged(new PreeditEvent("\u3042\u3044", 1, 0, 2)));
		assertTrue(input.composing());
		assertEquals("ab", input.text());
		assertEquals("あい", input.preeditText());
		assertEquals(0, input.compositionStart());
		assertEquals(1, input.compositionEnd());
		assertEquals(1, input.preeditCaretIndex());
		assertEquals("あい", input.preeditSelectedText());

		assertTrue(input.onPreeditCommitted("\u3042"));
		assertFalse(input.composing());
		assertEquals("あb", input.text());
		assertEquals(1, input.caretIndex());
		assertFalse(input.hasSelection());
	}

	@Test
	void preeditCancelAndFocusLossKeepCommittedText() {
		TextInput input = focused("keep");
		input.onKeyPressed(HOME);
		assertTrue(input.onPreeditChanged(new PreeditEvent("x", 1, 1, 1)));
		assertTrue(input.onPreeditCancelled());
		assertEquals("keep", input.text());
		assertFalse(input.composing());

		assertTrue(input.onPreeditChanged(new PreeditEvent("y", 1, 1, 1)));
		input.onFocusLost();
		assertFalse(input.composing());
		assertEquals("keep", input.text());
	}

	@Test
	void preeditCommitAppliesFilterAndRemainingMaxLength() {
		TextInput input = focused("ab").maxLength(3)
			.filter(value -> Character.isLetter(value));
		input.selectAll();

		assertTrue(input.onPreeditChanged(new PreeditEvent("c1d", 3, 0, 3)));
		assertTrue(input.onPreeditCommitted(null));
		assertEquals("cd", input.text());

		TestClipboard clipboard = new TestClipboard();
		clipboard.value = "123";
		TextInput invalid = focused("").clipboard(clipboard)
			.filter(value -> Character.isLetter(value));
		assertTrue(invalid.onPreeditChanged(new PreeditEvent("123", 3, 0, 3)));
		assertTrue(invalid.onPreeditCommitted("123"));
		assertEquals("", invalid.text());
	}

	@Test
	void focusAndMeasurementExposeRendererState() {
		TextInput input = new TextInput("name").placeholder("Type here");
		assertFalse(input.focused());
		assertFalse(input.onCharTyped('x'));

		input.onFocusGained();
		assertTrue(input.focused());
		input.onFocusLost();
		assertFalse(input.focused());

		Size measured = input.measure(Constraints.loose(300.0f, 100.0f));
		assertTrue(measured.width() >= 160.0f);
		assertTrue(measured.height() >= 24.0f);
		assertEquals("Type here", input.placeholder());
	}

	private static TextInput focused(String text) {
		TextInput input = new TextInput("input", text);
		input.arrange(Rect.of(0.0f, 0.0f, 200.0f, 24.0f));
		input.onFocusGained();
		return input;
	}

	private static KeyInput key(int code, int modifiers) {
		return new KeyInput(code, 0, modifiers, false);
	}

	private static final class TestClipboard implements TextInput.Clipboard {
		private String value = "";

		@Override
		public String get() {
			return value;
		}

		@Override
		public void set(String value) {
			this.value = value == null ? "" : value;
		}
	}
}
