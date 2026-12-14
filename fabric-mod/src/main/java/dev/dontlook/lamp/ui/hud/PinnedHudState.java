package dev.dontlook.lamp.ui.hud;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import dev.dontlook.lamp.ui.render.UiRenderer;
import dev.dontlook.lamp.ui.render.WidgetTreeRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/** Publishes the current pinned-window tree from ClickGUI to the HUD layer. */
public final class PinnedHudState {
	private static final WidgetTreeRenderer RENDERER = new WidgetTreeRenderer();

	private static WindowManager windows;
	private static ThemeTokens tokens;
	private static float userScale = 1.0f;

	private PinnedHudState() {
	}

	public static void update(WindowManager manager, ThemeTokens themeTokens, float scale) {
		windows = manager;
		tokens = themeTokens;
		userScale = Math.clamp(scale, 0.5f, 4.0f);
	}

	public static final class Element implements HudElement {
		@Override
		public void extractRenderState(GuiGraphicsExtractor graphics) {
			Minecraft minecraft = Minecraft.getInstance();
			if (windows == null || tokens == null || minecraft.gui.screen() != null) {
				return;
			}
			List<Window> pinned = windows.windows().stream()
				.filter(Window::pinned)
				.filter(Window::visible)
				.toList();
			if (pinned.isEmpty()) {
				return;
			}

			UiRenderer.beginFrame();
			UiRenderer ui = new UiRenderer(graphics, userScale);
			windows.setViewport(new Rect(0.0f, 0.0f, ui.width(), ui.height()));
			windows.layout();
			windows.applyClip();
			RENDERER.renderPinned(ui, pinned, tokens);
		}
	}
}
