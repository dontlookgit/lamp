package dev.dontlook.lamp.ui.core.input;

/** Keyboard event using the same key codes as Minecraft's input layer. */
public record KeyInput(int key, int scancode, int modifiers, boolean repeat) {
	public static final int KEY_SPACE = 32;
	public static final int KEY_ESCAPE = 256;
	public static final int KEY_ENTER = 257;
	public static final int KEY_TAB = 258;
	public static final int KEY_BACKSPACE = 259;
	public static final int KEY_DELETE = 261;
	public static final int KEY_LEFT = 263;
	public static final int KEY_RIGHT = 262;
	public static final int KEY_UP = 265;
	public static final int KEY_DOWN = 264;
	public static final int KEY_HOME = 268;
	public static final int KEY_END = 269;
	public static final int KEY_A = 65;
	public static final int KEY_Z = 90;
	public static final int KEY_C = 67;
	public static final int KEY_V = 86;
	public static final int KEY_X = 88;

	public boolean shiftDown() {
		return (modifiers & PointerEvent.SHIFT) != 0;
	}

	public boolean controlDown() {
		return (modifiers & PointerEvent.CONTROL) != 0;
	}

	public boolean altDown() {
		return (modifiers & PointerEvent.ALT) != 0;
	}
}
