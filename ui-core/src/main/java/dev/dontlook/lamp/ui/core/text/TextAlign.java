package dev.dontlook.lamp.ui.core.text;

public enum TextAlign {
	LEFT,
	CENTER,
	RIGHT;

	public float offset(float availableWidth, float lineWidth) {
		return switch (this) {
			case LEFT -> 0.0f;
			case CENTER -> (availableWidth - lineWidth) * 0.5f;
			case RIGHT -> availableWidth - lineWidth;
		};
	}
}
