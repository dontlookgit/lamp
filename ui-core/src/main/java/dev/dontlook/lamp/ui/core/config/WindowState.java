package dev.dontlook.lamp.ui.core.config;

/** Persisted geometry/state for one window. */
public record WindowState(
	String id,
	float x,
	float y,
	float width,
	float height,
	boolean collapsed,
	boolean pinned
) {
	public WindowState {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("Window state id must be non-empty");
		}
		width = Math.max(width, 1.0f);
		height = Math.max(height, 1.0f);
	}
}
