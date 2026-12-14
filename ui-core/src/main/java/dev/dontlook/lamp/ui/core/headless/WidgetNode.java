package dev.dontlook.lamp.ui.core.headless;

import dev.dontlook.lamp.ui.core.geom.Rect;

import java.util.List;

/** One widget in the semantic layout tree exported for agents and tests. */
public record WidgetNode(
	String id,
	String type,
	String text,
	Rect bounds,
	Rect clippedBounds,
	Rect contentBounds,
	int zIndex,
	boolean visible,
	boolean allowOverlap,
	boolean scrollContainer,
	List<WidgetNode> children
) {
	public WidgetNode {
		children = children == null ? List.of() : List.copyOf(children);
	}
}
