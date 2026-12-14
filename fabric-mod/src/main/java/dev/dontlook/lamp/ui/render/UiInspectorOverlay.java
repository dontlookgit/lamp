package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.ColorUtil;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.headless.UiInspector;
import dev.dontlook.lamp.ui.core.text.TextAlign;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;
import dev.dontlook.lamp.ui.core.window.WindowManager;

/** Compact runtime tree and frame-stat overlay. */
public final class UiInspectorOverlay {
	private static final UiInspector INSPECTOR = new UiInspector();

	public void render(
		UiRenderer ui,
		WindowManager windows,
		ThemeTokens tokens,
		float probeX,
		float probeY
	) {
		FrameStats.Snapshot stats = UiRenderer.frameStats();
		UiInspector.Snapshot snapshot = INSPECTOR.inspect(
			windows, probeX, probeY,
			new UiInspector.Metrics(
				stats.drawCalls(), stats.vertices(), stats.textQuads(),
				stats.scissorSwitches(), stats.pooledAllocations()
			)
		);

		int width = Math.min(330, Math.max(220, ui.width() - 24));
		int x = ui.width() - width - 12;
		int y = 12;
		int height = Math.min(260, 74 + snapshot.nodes().size() * 14);
		ui.rect(x, y, width, height, tokens.radiusMedium(),
			ColorUtil.withAlpha(tokens.elevated(), 0xEE),
			ColorUtil.withAlpha(tokens.surface(), 0xEE),
			tokens.borderWidth(), tokens.accent(), 8.0f, 2.0f,
			ColorUtil.withAlpha(tokens.shadow(), 0x70));
		ui.textMsdf("UI Inspector", x + 10, y + 7, 13.0f, tokens.textPrimary());
		ui.textMsdf(
			stats.drawCalls() + " states  " + stats.textQuads() + " glyphs  "
				+ stats.scissorSwitches() + " clips  " + snapshot.metrics().pooledAllocations()
				+ " pool allocs  " + stats.elapsedMillis() + " ms",
			x + 10, y + 25, 9.5f, tokens.textMuted()
		);
		ui.textMsdf(
			snapshot.hitTarget() == null
				? "hit: none"
				: "hit: " + snapshot.hitTarget().id() + " [" + snapshot.hitTarget().type() + "]",
			x + 10, y + 39, 10.0f, tokens.accentAlt()
		);
		ui.textMsdf(
			"probe " + Math.round(probeX) + "," + Math.round(probeY)
				+ "  nodes " + snapshot.nodes().size(),
			x + 10, y + 53, 9.5f, tokens.textMuted()
		);

		int lineY = y + 70;
		int first = Math.max(0, Math.min(snapshot.nodes().size() - 1,
			snapshot.nodes().indexOf(
				snapshot.nodes().stream()
					.filter(node -> node.id().equals(snapshot.hitTarget() == null ? "" : snapshot.hitTarget().id()))
					.findFirst().orElse(null)
			)
		));
		for (int i = first; i < snapshot.nodes().size() && lineY < y + height - 10; i++) {
			UiInspector.Node node = snapshot.nodes().get(i);
			String marker = node.fullyVisible() ? "" : " clip";
			String line = "  ".repeat(Math.min(node.depth(), 3))
				+ node.id() + " " + Math.round(node.bounds().width()) + "x"
				+ Math.round(node.bounds().height()) + marker;
			ui.textMsdf(line, x + 10, lineY, 9.0f,
				node.enabled() ? tokens.textPrimary() : tokens.textMuted(),
				width - 20, 1, TextAlign.LEFT, true);
			lineY += 14;
		}

		if (snapshot.hitTarget() != null) {
			Rect target = snapshot.hitTarget().bounds();
			ui.rect(target.x(), target.y(), target.width(), target.height(), 2.0f,
				0, 0, 1.0f, tokens.accentAlt(), 0.0f, 0.0f, 0);
		}
	}
}
