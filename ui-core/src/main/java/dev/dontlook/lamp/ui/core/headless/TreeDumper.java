package dev.dontlook.lamp.ui.core.headless;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;
import dev.dontlook.lamp.ui.core.widget.Container;
import dev.dontlook.lamp.ui.core.widget.ScrollContainer;
import dev.dontlook.lamp.ui.core.widget.Widget;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.WindowManager;

import java.util.ArrayList;
import java.util.List;

/** Converts the retained widget tree into a JSON-friendly semantic tree. */
public final class TreeDumper {
	private TreeDumper() {
	}

	public static UiTree dump(WindowManager windows, String themeId, ThemeTokens tokens) {
		List<WidgetNode> roots = new ArrayList<>();
		int z = 0;
		for (Window window : windows.windows()) {
			roots.add(node(window, z++));
		}
		return new UiTree(UiTree.CURRENT_SCHEMA, themeId, tokens, windows.viewport(), roots);
	}

	private static WidgetNode node(Widget widget, int zIndex) {
		Rect content = contentBounds(widget);
		List<WidgetNode> children = new ArrayList<>();

		if (widget instanceof Window window) {
			children.add(node(window.body(), 0));
		} else if (widget instanceof Container container) {
			int index = 0;
			for (Widget child : container.children()) {
				children.add(node(child, index++));
			}
		}

		return new WidgetNode(
			widget.id(),
			widget.type(),
			widget.displayText(),
			widget.bounds(),
			widget.clippedBounds(),
			content,
			zIndex,
			widget.visible(),
			widget.overlapAllowed(),
			widget instanceof ScrollContainer,
			children
		);
	}

	private static Rect contentBounds(Widget widget) {
		if (widget instanceof Window window) {
			return window.contentBounds();
		}
		if (widget instanceof Container container) {
			return widget.bounds().inset(container.padding());
		}
		return widget.bounds();
	}
}
