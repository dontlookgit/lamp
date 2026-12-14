package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.text.TextMetrics;
import dev.dontlook.lamp.ui.core.window.Overlay;
import dev.dontlook.lamp.ui.core.window.WindowManager;

import java.util.List;
import java.util.function.Consumer;

/** Simple popup action list built on the overlay layer. */
public final class ContextMenu {
	private final WindowManager windows;
	private final Overlay overlay;
	private boolean open = true;

	private ContextMenu(WindowManager windows, Overlay overlay) {
		this.windows = windows;
		this.overlay = overlay;
	}

	public static ContextMenu show(
		WindowManager windows,
		Window owner,
		float x,
		float y,
		List<String> actions,
		Consumer<String> onSelected
	) {
		if (windows == null || owner == null || actions == null || actions.isEmpty()) {
			throw new IllegalArgumentException("Context menu needs a manager, owner and actions");
		}
		VStack content = new VStack("context.menu").padding(Insets.all(4.0f)).gap(3.0f);
		float width = 120.0f;
		for (String action : actions) {
			if (action == null || action.isBlank()) {
				continue;
			}
			width = Math.max(width, TextMetrics.APPROXIMATE.width(action, 11.0f) + 28.0f);
		}
		float menuWidth = Math.min(width, windows.viewport().width());
		float menuX = Math.clamp(x, 0.0f, Math.max(0.0f, windows.viewport().width() - menuWidth));
		ContextMenu[] holder = new ContextMenu[1];
		for (String action : actions) {
			if (action == null || action.isBlank()) {
				continue;
			}
			content.add(new Button("context." + action, action).onClick(() -> {
				if (holder[0] != null) {
					holder[0].close();
				}
				if (onSelected != null) {
					onSelected.accept(action);
				}
			}));
		}
		float height = Math.min(
			windows.viewport().height(),
			8.0f + content.children().size() * 24.0f
				+ Math.max(0, content.children().size() - 1) * 3.0f
		);
		float menuY = Math.clamp(y, 0.0f, Math.max(0.0f, windows.viewport().height() - height));
		Overlay overlay = new Overlay(
			owner.id() + ".context", owner, content, new Rect(menuX, menuY, menuWidth, height)
		);
		holder[0] = new ContextMenu(windows, overlay);
		overlay.onClosed(() -> holder[0].open = false);
		windows.addOverlay(overlay);
		windows.layout();
		return holder[0];
	}

	public boolean open() {
		return open && overlay.open();
	}

	public Overlay overlay() {
		return overlay;
	}

	public void close() {
		if (open) {
			windows.removeOverlay(overlay);
		}
	}
}
