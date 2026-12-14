package dev.dontlook.lamp.ui.core.input;

/**
 * Transient IME composition state. Indices are UTF-16 offsets into
 * {@code text}; they never alter the committed widget value.
 */
public record PreeditEvent(
	String text,
	int caret,
	int selectionStart,
	int selectionEnd
) {
	public PreeditEvent {
		text = text == null ? "" : text;
		caret = Math.clamp(caret, 0, text.length());
		selectionStart = Math.clamp(selectionStart, 0, text.length());
		selectionEnd = Math.clamp(selectionEnd, 0, text.length());
	}

	public boolean hasSelection() {
		return selectionStart != selectionEnd;
	}

	public int normalizedSelectionStart() {
		return Math.min(selectionStart, selectionEnd);
	}

	public int normalizedSelectionEnd() {
		return Math.max(selectionStart, selectionEnd);
	}
}
