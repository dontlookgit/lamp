package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.ColorUtil;
import dev.dontlook.lamp.ui.core.feedback.ToastQueue;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;

import java.util.List;

/** Bottom-right animated notification renderer. */
public final class ToastOverlay {
	/**
	 * Routes a pointer click to the action label of the topmost visible toast.
	 * Coordinates are in logical UI units, matching {@link #render}.
	 */
	public boolean click(
		ToastQueue queue,
		float viewportWidth,
		float viewportHeight,
		float mouseX,
		float mouseY
	) {
		List<ToastQueue.Visible> visible = queue.visible();
		float width = Math.min(310.0f, Math.max(180.0f, viewportWidth - 24.0f));
		float bottom = viewportHeight - 18.0f;
		for (int i = visible.size() - 1; i >= 0; i--) {
			ToastQueue.Visible item = visible.get(i);
			float height = item.toast().message().isEmpty() ? 42.0f : 60.0f;
			bottom -= height;
			float x = viewportWidth - width - 12.0f;
			float y = bottom;
			if (item.opacity() > 0.25f
				&& item.toast().actionLabel() != null
				&& !item.toast().actionLabel().isBlank()
				&& mouseX >= x + 8.0f
				&& mouseX <= x + width - 8.0f
				&& mouseY >= y + height - 22.0f
				&& mouseY <= y + height - 4.0f) {
				return queue.invokeAction(item.toast().id());
			}
			bottom -= 8.0f;
		}
		return false;
	}

	public void render(UiRenderer ui, ToastQueue queue, ThemeTokens tokens) {
		List<ToastQueue.Visible> visible = queue.visible();
		int width = Math.min(310, Math.max(180, ui.width() - 24));
		int bottom = ui.height() - 18;
		for (int i = visible.size() - 1; i >= 0; i--) {
			ToastQueue.Visible item = visible.get(i);
			int height = item.toast().message().isEmpty() ? 42 : 60;
			bottom -= height;
			int x = ui.width() - width - 12;
			int y = bottom;
			int alpha = Math.round(item.opacity() * 255.0f);
			int fill = ColorUtil.withAlpha(tokens.elevated(), Math.min(alpha, 0xE8));
			int border = ColorUtil.withAlpha(tokens.accent(), alpha);
			ui.rect(x, y, width, height, tokens.radiusMedium(),
				fill, fill, tokens.borderWidth(), border,
				7.0f, 2.0f, ColorUtil.withAlpha(tokens.shadow(), alpha / 2));
			ui.textMsdf(item.toast().title(), x + 10, y + 7, 12.0f,
				ColorUtil.withAlpha(tokens.textPrimary(), alpha), width - 20, 1,
				dev.dontlook.lamp.ui.core.text.TextAlign.LEFT, true);
			if (!item.toast().message().isEmpty()) {
				ui.textMsdf(item.toast().message(), x + 10, y + 25, 10.0f,
					ColorUtil.withAlpha(tokens.textMuted(), alpha), width - 20, 1,
					dev.dontlook.lamp.ui.core.text.TextAlign.LEFT, true);
			}
			if (item.toast().actionLabel() != null && !item.toast().actionLabel().isBlank()) {
				ui.textMsdf(item.toast().actionLabel(), x + 10, y + height - 15, 9.0f,
					ColorUtil.withAlpha(tokens.accentAlt(), alpha), width - 20, 1,
					dev.dontlook.lamp.ui.core.text.TextAlign.RIGHT, true);
			}
			bottom -= 8;
		}
	}
}
