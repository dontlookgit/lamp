package dev.dontlook.lamp.ui.core.input;

public enum PointerButton {
	LEFT(0),
	RIGHT(1),
	MIDDLE(2),
	UNKNOWN(-1);

	private final int mcButton;

	PointerButton(int mcButton) {
		this.mcButton = mcButton;
	}

	public int mcButton() {
		return mcButton;
	}

	public static PointerButton fromMc(int button) {
		return switch (button) {
			case 0 -> LEFT;
			case 1 -> RIGHT;
			case 2 -> MIDDLE;
			default -> UNKNOWN;
		};
	}
}
