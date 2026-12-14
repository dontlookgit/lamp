package dev.dontlook.lamp.ui.core.headless;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.widget.Container;
import dev.dontlook.lamp.ui.core.widget.Widget;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.Overlay;
import dev.dontlook.lamp.ui.core.window.WindowManager;

import java.util.ArrayList;
import java.util.List;

/** Runtime flattening of the retained tree plus hit-test and frame diagnostics. */
public final class UiInspector {
	public Snapshot inspect(
		WindowManager windows,
		float probeX,
		float probeY,
		Metrics metrics
	) {
		List<Node> nodes = new ArrayList<>();
		for (Window window : windows.windows()) {
			nodes.add(node(window, 0));
			flatten(window.body(), 1, nodes);
		}
		for (Overlay overlay : windows.allOverlays()) {
			if (overlay.open()) {
				flatten(overlay.content(), 0, nodes);
			}
		}
		Overlay hitOverlay = windows.topOverlayAt(probeX, probeY);
		Window hitWindow = hitOverlay == null ? windows.topAt(probeX, probeY) : null;
		Widget hit = hitOverlay != null
			? hitOverlay.hitTestDeep(probeX, probeY)
			: hitWindow == null ? null : hitWindow.hitTestDeep(probeX, probeY);
		HitTarget target = hit == null
			? null
			: new HitTarget(hit.id(), hit.type(), hit.bounds(), hit.clippedBounds());
		return new Snapshot(
			windows.viewport(), probeX, probeY,
			hitWindow == null ? null : hitWindow.id(),
			nodes, target, metrics == null ? Metrics.EMPTY : metrics
		);
	}

	private static void flatten(Widget widget, int depth, List<Node> out) {
		out.add(node(widget, depth));
		if (widget instanceof Container container) {
			for (Widget child : container.children()) {
				if (child.visible()) {
					flatten(child, depth + 1, out);
				}
			}
		}
	}

	private static Node node(Widget widget, int depth) {
		return new Node(
			widget.id(), widget.type(), depth,
			widget.bounds(), widget.clippedBounds(),
			widget.clippedBounds().equals(widget.bounds()),
			widget.visible(), widget.enabled()
		);
	}

	public record Node(
		String id,
		String type,
		int depth,
		Rect bounds,
		Rect clippedBounds,
		boolean fullyVisible,
		boolean visible,
		boolean enabled
	) {
	}

	public record HitTarget(String id, String type, Rect bounds, Rect clippedBounds) {
	}

	public record Metrics(
		long drawCalls,
		long vertices,
		long textQuads,
		long scissorSwitches,
		int pooledAllocations
	) {
		public static final Metrics EMPTY = new Metrics(0, 0, 0, 0, 0);
	}

	public record Snapshot(
		Rect viewport,
		float probeX,
		float probeY,
		String hitWindowId,
		List<Node> nodes,
		HitTarget hitTarget,
		Metrics metrics
	) {
		public Snapshot {
			nodes = nodes == null ? List.of() : List.copyOf(nodes);
		}
	}
}
