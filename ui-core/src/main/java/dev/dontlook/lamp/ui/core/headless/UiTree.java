package dev.dontlook.lamp.ui.core.headless;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;

import java.util.List;

/** Deterministic semantic snapshot of the whole mounted UI. */
public record UiTree(
	int schemaVersion,
	String themeId,
	ThemeTokens tokens,
	Rect viewport,
	List<WidgetNode> windows
) {
	public static final int CURRENT_SCHEMA = 1;

	public UiTree {
		windows = windows == null ? List.of() : List.copyOf(windows);
	}
}
