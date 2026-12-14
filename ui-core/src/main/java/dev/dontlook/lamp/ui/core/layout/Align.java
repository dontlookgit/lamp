package dev.dontlook.lamp.ui.core.layout;

public enum Align {
	START,
	CENTER,
	END,
	STRETCH;

	public float offset(float freeSpace) {
		return switch (this) {
			case START, STRETCH -> 0.0f;
			case CENTER -> freeSpace * 0.5f;
			case END -> freeSpace;
		};
	}
}
