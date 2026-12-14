package dev.dontlook.lamp.ui.core.input;

/** A widget that can own keyboard focus (text inputs, lists, key pickers). */
public interface Focusable {
	void onFocusGained();

	void onFocusLost();

	boolean onKeyPressed(KeyInput event);

	default boolean onCharTyped(char character) {
		return false;
	}

	default boolean onCodePointTyped(int codePoint) {
		return Character.isBmpCodePoint(codePoint) && onCharTyped((char) codePoint);
	}

	default boolean onPreeditChanged(PreeditEvent event) {
		return false;
	}

	default boolean onPreeditCommitted(String text) {
		return false;
	}

	default boolean onPreeditCancelled() {
		return false;
	}
}
