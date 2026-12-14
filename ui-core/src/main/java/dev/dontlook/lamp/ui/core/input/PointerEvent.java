package dev.dontlook.lamp.ui.core.input;

/**
 * Pointer event in UI units. Modifier bits match the GLFW bits Minecraft uses,
 * so the renderer can forward them without translating.
 */
public record PointerEvent(float x, float y, PointerButton button, int modifiers) {
	public static final int SHIFT = 0x1;
	public static final int CONTROL = 0x2;
	public static final int ALT = 0x4;
	public static final int SUPER = 0x8;

	public boolean shiftDown() {
		return (modifiers & SHIFT) != 0;
	}

	public boolean controlDown() {
		return (modifiers & CONTROL) != 0;
	}

	public boolean altDown() {
		return (modifiers & ALT) != 0;
	}

	public PointerEvent withPosition(float nx, float ny) {
		return new PointerEvent(nx, ny, button, modifiers);
	}
}
