package dev.dontlook.lamp.ui.core.theme;

/** Named token set. Widget logic never hard-codes colours or radii. */
public record Theme(String id, String name, ThemeTokens tokens) {
	public Theme {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("Theme id must be non-empty");
		}
		if (name == null || name.isBlank()) {
			name = id;
		}
	}
}
