package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.ColorUtil;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.icon.IconView;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.text.TextAlign;
import dev.dontlook.lamp.ui.core.text.TextMetrics;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.CollapsibleSection;
import dev.dontlook.lamp.ui.core.widget.ColorPicker;
import dev.dontlook.lamp.ui.core.widget.Container;
import dev.dontlook.lamp.ui.core.widget.Dropdown;
import dev.dontlook.lamp.ui.core.widget.KeybindPicker;
import dev.dontlook.lamp.ui.core.widget.Label;
import dev.dontlook.lamp.ui.core.widget.ScrollContainer;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.SpriteButton;
import dev.dontlook.lamp.ui.core.widget.SpriteImage;
import dev.dontlook.lamp.ui.core.widget.TextInput;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import dev.dontlook.lamp.ui.core.widget.Widget;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.Overlay;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Draws the retained, already-arranged widget tree. Interaction remains in
 * ui-core; this class only maps semantic widget state to Lamp render calls.
 */
public final class WidgetTreeRenderer implements AutoCloseable {
	private static final Logger LOGGER = LoggerFactory.getLogger("lamp");

	private final Map<Window, WindowSurface> surfaces = new IdentityHashMap<>();
	private boolean surfacesEnabled = !"false".equalsIgnoreCase(setting("lamp.ui.cache", "LAMP_UI_CACHE"));
	private boolean verifySurfaces = "true".equalsIgnoreCase(setting("lamp.ui.cache.verify", "LAMP_UI_CACHE_VERIFY"));
	private long frame;
	private long verifiedFrames;
	private long verifyMismatches;

	private static String setting(String property, String environment) {
		String value = System.getProperty(property);
		return value != null ? value : System.getenv(environment);
	}

	/** Draws unchanged windows from cached textures ({@code -Dlamp.ui.cache=false} disables). */
	public WidgetTreeRenderer surfaces(boolean enabled) {
		surfacesEnabled = enabled;
		if (!enabled) {
			close();
		}
		return this;
	}

	/**
	 * Re-captures every window that would be drawn from cache and checks its
	 * state stream against the cached one ({@code -Dlamp.ui.cache.verify=true}).
	 */
	public WidgetTreeRenderer verifySurfaces(boolean enabled) {
		verifySurfaces = enabled;
		return this;
	}

	public long verifiedWindowFrames() {
		return verifiedFrames;
	}

	public long verifyMismatches() {
		return verifyMismatches;
	}

	public void render(UiRenderer ui, WindowManager windows, ThemeTokens tokens) {
		frame++;
		for (Window window : windows.windows()) {
			if (window.visible()) {
				cachedWindow(ui, window, tokens);
			}
		}
		if (!surfaces.isEmpty()) {
			Iterator<WindowSurface> it = surfaces.values().iterator();
			while (it.hasNext()) {
				WindowSurface surface = it.next();
				if (surface.lastFrame != frame) {
					surface.close();
					it.remove();
				}
			}
		}
		for (Overlay overlay : windows.allOverlays()) {
			if (overlay.open()) {
				overlay(ui, overlay, tokens);
			}
		}
	}

	public void renderPinned(UiRenderer ui, List<Window> windows, ThemeTokens tokens) {
		for (Window window : windows) {
			if (window.visible()) {
				window(ui, window, tokens);
			}
		}
	}

	@Override
	public void close() {
		for (WindowSurface surface : surfaces.values()) {
			surface.close();
		}
		surfaces.clear();
	}

	private void cachedWindow(UiRenderer ui, Window window, ThemeTokens tokens) {
		if (!surfacesEnabled || !ui.surfacesSupported()) {
			window(ui, window, tokens);
			return;
		}
		WindowSurface surface = surfaces.computeIfAbsent(window, key -> new WindowSurface());
		surface.lastFrame = frame;
		long revision = window.revision();
		boolean reusable = ui.surfaceMatches(surface, revision, tokens);
		if (reusable && !verifySurfaces) {
			ui.compositeSurface(surface);
			return;
		}
		// Capturing walks nothing extra; the safety walk only runs when redrawing.
		if (!reusable && !window.subtreeCacheSafe()) {
			surface.invalidate();
			window(ui, window, tokens);
			return;
		}

		ui.beginSurface();
		window(ui, window, tokens);
		if (reusable) {
			verifiedFrames++;
			if (ui.surfaceCaptureHash() == surface.contentHash()) {
				ui.discardSurface(surface);
				return;
			}
			verifyMismatches++;
			LOGGER.warn("Lamp window surface for '{}' was stale at revision {}", window.id(), revision);
		}
		ui.endSurface(surface, revision, tokens, verifySurfaces);
	}

	private void overlay(UiRenderer ui, Overlay overlay, ThemeTokens tokens) {
		Rect bounds = overlay.bounds();
		ui.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), tokens.radiusMedium(),
			ColorUtil.withAlpha(tokens.elevated(), 0xF8),
			ColorUtil.withAlpha(tokens.surface(), 0xF8),
			tokens.borderWidth(), tokens.accent(),
			tokens.shadowBlur(), 6.0f, ColorUtil.withAlpha(tokens.shadow(), 0x88));
		ui.pushRoundedClip(bounds.x(), bounds.y(), bounds.right(), bounds.bottom(),
			tokens.radiusMedium());
		drawWidget(ui, overlay.content(), tokens);
		ui.popClip();
	}

	private void window(UiRenderer ui, Window window, ThemeTokens tokens) {
		Rect frame = window.frame();
		float radius = tokens.radiusLarge();
		int fillTop = ColorUtil.withAlpha(tokens.surface(), 0xF2);
		int fillBottom = ColorUtil.withAlpha(tokens.surfaceAlt(), 0xF2);
		ui.rect(frame.x(), frame.y(), frame.width(), frame.height(), radius,
			fillTop, fillBottom, tokens.borderWidth(), tokens.border(),
			tokens.shadowBlur(), 5.0f, ColorUtil.withAlpha(tokens.shadow(), 0x78));

		Rect header = window.headerBounds();
		ui.rect(header.x(), header.y(), header.width(), header.height(),
			radius, radius, 0.0f, 0.0f,
			ColorUtil.withAlpha(tokens.elevated(), 0xE8), ColorUtil.withAlpha(tokens.elevated(), 0xC0),
			0.0f, 0, 0.0f, 0.0f, 0.0f, 0);

		float chromeLeft = window.closeButtonBounds().isEmpty()
			? header.right() - 8.0f
			: window.collapseButtonBounds().x() - 7.0f;
		float titleX = header.x() + 12.0f;
		float titleSize = tokens.fontSizeTitle();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(titleSize);
		float titleY = header.y() + (header.height() - lineHeight) * 0.5f;
		ui.textMsdf(
			window.title(), titleX, titleY, titleSize, tokens.textPrimary(),
			Math.max(0.0f, chromeLeft - titleX), 1, TextAlign.LEFT, true
		);

		chromeButton(ui, window, Window.ChromePart.COLLAPSE, window.collapsed() ? ">" : "v", tokens);
		chromeButton(ui, window, Window.ChromePart.PIN, "*", tokens);
		chromeButton(ui, window, Window.ChromePart.CLOSE, "x", tokens);

		if (!window.collapsed()) {
			Rect content = window.contentBounds();
			ui.pushRoundedClip(
				content.x(), content.y(), content.right(), content.bottom(),
				frame.x(), frame.y(), frame.width(), frame.height(),
				radius
			);
			drawChildren(ui, window.body(), tokens);
			ui.popClip();
		}
	}

	private void chromeButton(
		UiRenderer ui, Window window, Window.ChromePart part, String icon, ThemeTokens tokens
	) {
		Rect bounds = window.chromeButtonBounds(part);
		if (bounds.isEmpty()) {
			return;
		}
		boolean hovered = window.isChromeHovered(part);
		boolean pressed = window.pressedChrome() == part;
		int fill = hovered ? tokens.surfaceAlt() : ColorUtil.withAlpha(tokens.surface(), 0x90);
		if (pressed) {
			fill = tokens.accent();
		}
		int text = pressed ? 0xFFFFFFFF : hovered ? tokens.textPrimary() : tokens.textMuted();
		ui.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height(),
			tokens.radiusSmall(), fill, fill, 0.0f, 0, 0.0f, 0.0f, 0);
		float size = tokens.fontSizeSmall();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(size);
		ui.textMsdf(icon, bounds.x(), bounds.y() + (bounds.height() - lineHeight) * 0.5f,
			size, text, bounds.width(), 1, TextAlign.CENTER, false);
	}

	private void drawChildren(UiRenderer ui, Container container, ThemeTokens tokens) {
		for (Widget child : container.children()) {
			drawWidget(ui, child, tokens);
		}
	}

	private void drawWidget(UiRenderer ui, Widget widget, ThemeTokens tokens) {
		if (!widget.visible() || widget.clippedBounds().isEmpty()) {
			return;
		}
		if (widget instanceof Label label) {
			label(ui, label, tokens);
		} else if (widget instanceof IconView icon) {
			Rect bounds = icon.bounds();
			ui.rect(
				bounds.x(), bounds.y(), bounds.width(), bounds.height(),
				tokens.radiusSmall(), 0xFFE6EAF5, 0xFFE6EAF5,
				Math.max(0.5f, tokens.borderWidth()), tokens.accent(),
				2.0f, 1.0f, ColorUtil.withAlpha(tokens.shadow(), 0x38)
			);
			sprite(ui, icon.skin(), icon.bounds());
		} else if (widget instanceof SpriteImage image) {
			sprite(ui, image.skin(), image.bounds());
		} else if (widget instanceof SpriteButton button) {
			spriteButton(ui, button, tokens);
		} else if (widget instanceof Button button) {
			button(ui, button, tokens);
		} else if (widget instanceof ToggleSwitch toggle) {
			ui.toggleSwitch(toggle, tokens);
		} else if (widget instanceof Slider slider) {
			ui.slider(slider, tokens);
		} else if (widget instanceof TextInput input) {
			textInput(ui, input, tokens);
		} else if (widget instanceof Dropdown dropdown) {
			dropdown(ui, dropdown, tokens);
		} else if (widget instanceof Dropdown.Popup popup) {
			dropdownPopup(ui, popup.dropdown(), tokens);
		} else if (widget instanceof KeybindPicker picker) {
			keybind(ui, picker, tokens);
		} else if (widget instanceof ColorPicker picker) {
			colorPicker(ui, picker, tokens);
		} else if (widget instanceof ColorPicker.Popup popup) {
			colorPickerPopup(ui, popup.picker(), tokens);
		} else if (widget instanceof CollapsibleSection section) {
			collapsible(ui, section, tokens);
		} else if (widget instanceof ScrollContainer scroll) {
			Rect clip = scroll.clippedBounds();
			ui.pushClip(clip.x(), clip.y(), clip.right(), clip.bottom());
			drawChildren(ui, scroll, tokens);
			ui.popClip();
		} else if (widget instanceof Container container) {
			drawChildren(ui, container, tokens);
		}
	}

	private void spriteButton(UiRenderer ui, SpriteButton button, ThemeTokens tokens) {
		Rect bounds = button.bounds();
		sprite(ui, button.skin(), bounds);
		if (button.focused()) {
			ui.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height(),
				tokens.radiusSmall(), 0x00000000, 0x00000000,
				Math.max(1.5f, tokens.borderWidth()), tokens.accent(),
				5.0f, 0.0f, ColorUtil.withAlpha(tokens.accent(), 0x40));
		}
		int text = button.enabled() ? tokens.textPrimary() : tokens.textMuted();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(button.fontSize());
		ui.textMsdf(
			button.displayText(), bounds.x(), bounds.y() + (bounds.height() - lineHeight) * 0.5f,
			button.fontSize(), text, bounds.width(), 1, TextAlign.CENTER, true
		);
	}

	private static void sprite(UiRenderer ui, SpriteSkin skin, Rect bounds) {
		if (skin.nineSlice()) {
			ui.nineSlice(skin, bounds.x(), bounds.y(), bounds.width(), bounds.height());
		} else {
			ui.sprite(skin, bounds.x(), bounds.y(), bounds.width(), bounds.height());
		}
	}

	private void colorPicker(UiRenderer ui, ColorPicker picker, ThemeTokens tokens) {
		Rect bounds = picker.bounds();
		int border = picker.focused() || picker.open() ? tokens.accent() : tokens.border();
		ui.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), tokens.radiusSmall(),
			tokens.surfaceAlt(), tokens.surfaceAlt(), tokens.borderWidth(), border,
			picker.hovered() ? 5.0f : 2.0f, 1.0f, ColorUtil.withAlpha(tokens.shadow(), 0x40));
		float swatch = Math.max(8.0f, bounds.height() - 12.0f);
		ui.rect(bounds.x() + 6.0f, bounds.y() + 6.0f, swatch, swatch, tokens.radiusSmall(),
			picker.color(), picker.color(), 0.5f, tokens.border(), 0.0f, 0.0f, 0);
		float font = tokens.fontSizeBody();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(font);
		ui.textMsdf(picker.hex(), bounds.x() + swatch + 14.0f,
			bounds.y() + (bounds.height() - lineHeight) * 0.5f,
			font, tokens.textPrimary(), bounds.width() - swatch - 22.0f,
			1, TextAlign.LEFT, false);
	}

	private void colorPickerPopup(UiRenderer ui, ColorPicker picker, ThemeTokens tokens) {
		Rect plane = picker.planeBounds();
		int columns = 12;
		int rows = 8;
		float cellW = plane.width() / columns;
		float cellH = plane.height() / rows;
		for (int row = 0; row < rows; row++) {
			float value = 1.0f - (row + 0.5f) / rows;
			for (int column = 0; column < columns; column++) {
				float saturation = (column + 0.5f) / columns;
				int cell = ColorPicker.hsvColor(picker.hue(), saturation, value, 255);
				ui.rect(plane.x() + column * cellW, plane.y() + row * cellH,
					cellW + 0.5f, cellH + 0.5f, 0.0f,
					cell, cell, 0.0f, 0, 0.0f, 0.0f, 0);
			}
		}

		Rect hue = picker.hueBarBounds();
		int hueSegments = 24;
		float hueWidth = hue.width() / hueSegments;
		for (int i = 0; i < hueSegments; i++) {
			int segment = ColorPicker.pureHue((i + 0.5f) / hueSegments, 255);
			ui.rect(hue.x() + i * hueWidth, hue.y(), hueWidth + 0.5f, hue.height(), 0.0f,
				segment, segment, 0.0f, 0, 0.0f, 0.0f, 0);
		}

		Rect alpha = picker.alphaBarBounds();
		int checks = 12;
		float checkW = alpha.width() / checks;
		for (int i = 0; i < checks; i++) {
			int checker = i % 2 == 0 ? 0xFFD8DCE5 : 0xFF8A909C;
			ui.rect(alpha.x() + i * checkW, alpha.y(), checkW + 0.5f, alpha.height(), 0.0f,
				checker, checker, 0.0f, 0, 0.0f, 0.0f, 0);
		}
		int alphaSegments = 16;
		float alphaWidth = alpha.width() / alphaSegments;
		float baseHue = picker.hue();
		for (int i = 0; i < alphaSegments; i++) {
			float a = (i + 0.5f) / alphaSegments;
			int segment = ColorPicker.hsvColor(
				baseHue, picker.saturation(), picker.valueComponent(), Math.round(a * 255.0f)
			);
			ui.rect(alpha.x() + i * alphaWidth, alpha.y(), alphaWidth + 0.5f, alpha.height(), 0.0f,
				segment, segment, 0.0f, 0, 0.0f, 0.0f, 0);
		}

		float markerX = plane.x() + picker.saturation() * plane.width();
		float markerY = plane.y() + (1.0f - picker.valueComponent()) * plane.height();
		ui.rect(markerX - 4.0f, markerY - 4.0f, 8.0f, 8.0f, 4.0f,
			0x00000000, 0x00000000, 1.5f, 0xFFFFFFFF, 0.0f, 0.0f, 0);
		float hueX = hue.x() + picker.hue() * hue.width();
		ui.rect(hueX - 2.0f, hue.y() - 2.0f, 4.0f, hue.height() + 4.0f, 2.0f,
			0xFFFFFFFF, 0xFFFFFFFF, 0.0f, 0, 0.0f, 0.0f, 0);
		float alphaX = alpha.x() + picker.alpha() * alpha.width();
		ui.rect(alphaX - 2.0f, alpha.y() - 2.0f, 4.0f, alpha.height() + 4.0f, 2.0f,
			0xFFFFFFFF, 0xFFFFFFFF, 0.0f, 0, 0.0f, 0.0f, 0);

		Rect hex = picker.hexBounds();
		ui.rect(hex.x(), hex.y(), hex.width(), hex.height(), tokens.radiusSmall(),
			tokens.surfaceAlt(), tokens.surfaceAlt(), tokens.borderWidth(),
			picker.hexEditing() ? tokens.accent() : tokens.border(),
			0.0f, 0.0f, 0);
		float font = tokens.fontSizeBody();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(font);
		String hexText = picker.hexEditing() ? picker.hexBuffer() + "|" : picker.hex();
		ui.textMsdf(hexText, hex.x() + 8.0f, hex.y() + (hex.height() - lineHeight) * 0.5f,
			font, tokens.textPrimary(), hex.width() - 16.0f, 1, TextAlign.LEFT, true);
	}

	private void keybind(UiRenderer ui, KeybindPicker picker, ThemeTokens tokens) {
		Rect bounds = picker.bounds();
		int fill = picker.capturing()
			? ColorUtil.withAlpha(tokens.accent(), 0x45)
			: picker.hovered() ? tokens.elevated() : tokens.surfaceAlt();
		int border = picker.capturing() || picker.focused() ? tokens.accent() : tokens.border();
		ui.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), tokens.radiusSmall(),
			fill, fill, tokens.borderWidth(), border,
			picker.capturing() ? 6.0f : 2.0f, 1.0f,
			ColorUtil.withAlpha(tokens.shadow(), 0x48));
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(picker.fontSize());
		ui.textMsdf(
			picker.displayText(), bounds.x() + 9.0f,
			bounds.y() + (bounds.height() - lineHeight) * 0.5f,
			picker.fontSize(), tokens.textPrimary(),
			bounds.width() - 18.0f, 1, TextAlign.LEFT, true
		);
	}

	private void collapsible(UiRenderer ui, CollapsibleSection section, ThemeTokens tokens) {
		Rect header = section.headerBounds();
		ui.rect(header.x(), header.y(), header.width(), header.height(), tokens.radiusSmall(),
			ColorUtil.withAlpha(section.focused() ? tokens.surfaceAlt() : tokens.elevated(), 0xE8),
			ColorUtil.withAlpha(tokens.elevated(), 0xC8),
			tokens.borderWidth(), section.focused() ? tokens.accent() : tokens.border(),
			section.focused() ? 5.0f : 2.0f, 1.0f,
			ColorUtil.withAlpha(tokens.shadow(), 0x38));
		float font = tokens.fontSizeBody();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(font);
		float y = header.y() + (header.height() - lineHeight) * 0.5f;
		ui.textMsdf(section.chevron(), header.x() + 8.0f, y, font,
			tokens.accent(), 16.0f, 1, TextAlign.LEFT, false);
		ui.textMsdf(section.title(), header.x() + 27.0f, y, font,
			tokens.textPrimary(), Math.max(0.0f, header.width() - 35.0f),
			1, TextAlign.LEFT, true);

		if (section.expansion() <= 0.001f) {
			return;
		}
		Rect content = section.contentBounds();
		ui.pushClip(content.x(), content.y(), content.right(), content.bottom());
		for (Widget child : section.content().children()) {
			drawWidget(ui, child, tokens);
		}
		ui.popClip();
	}

	private void label(UiRenderer ui, Label label, ThemeTokens tokens) {
		Rect bounds = label.bounds();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(label.fontSize());
		int color = label.muted() ? tokens.textMuted() : tokens.textPrimary();
		ui.textMsdf(
			label.displayText(), bounds.x(), bounds.y() + (bounds.height() - lineHeight) * 0.5f,
			label.fontSize(), color,
			bounds.width(), 1, TextAlign.LEFT, true
		);
		if (label.bold()) {
			ui.textMsdf(
				label.displayText(), bounds.x() + 0.6f,
				bounds.y() + (bounds.height() - lineHeight) * 0.5f,
				label.fontSize(), color, bounds.width(), 1, TextAlign.LEFT, true
			);
		}
	}

	private void button(UiRenderer ui, Button button, ThemeTokens tokens) {
		Rect bounds = button.bounds();
		int fill = button.pressed()
			? tokens.accent()
			: button.hovered() || button.focused() ? tokens.elevated() : tokens.surfaceAlt();
		int border = button.hovered() || button.pressed() || button.focused()
			? tokens.accent()
			: tokens.border();
		int text = button.pressed() ? 0xFFFFFFFF : tokens.textPrimary();
		if (!button.enabled()) {
			fill = ColorUtil.withAlpha(fill, 0x70);
			text = tokens.textMuted();
		}
		ui.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), tokens.radiusSmall(),
			fill, fill, tokens.borderWidth(), border,
			button.hovered() || button.focused() ? 5.0f : 2.0f,
			1.0f, ColorUtil.withAlpha(tokens.shadow(), 0x48));
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(button.fontSize());
		ui.textMsdf(button.displayText(), bounds.x(), bounds.y() + (bounds.height() - lineHeight) * 0.5f,
			button.fontSize(), text, bounds.width(), 1, TextAlign.CENTER, true);
	}

	private void textInput(UiRenderer ui, TextInput input, ThemeTokens tokens) {
		Rect bounds = input.bounds();
		Rect textBounds = input.textBounds();
		int fill = input.focused() ? tokens.elevated() : tokens.surfaceAlt();
		int border = input.focused() ? tokens.accent() : tokens.border();
		if (!input.enabled()) {
			fill = ColorUtil.withAlpha(fill, 0x70);
			border = ColorUtil.withAlpha(border, 0x80);
		}
		ui.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), tokens.radiusSmall(),
			fill, fill, tokens.borderWidth(), border,
			input.focused() ? 5.0f : 2.0f, 1.0f, ColorUtil.withAlpha(tokens.shadow(), 0x40));

		ui.pushClip(textBounds.x(), textBounds.y(), textBounds.right(), textBounds.bottom());
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(input.fontSize());
		float textY = textBounds.y() + (textBounds.height() - lineHeight) * 0.5f;
		if (input.hasSelection()) {
			float left = Math.max(textBounds.x(), input.selectionLeftX());
			float right = Math.min(textBounds.right(), input.selectionRightX());
			if (right > left) {
				ui.rect(left, textY - 1.0f, right - left, lineHeight + 2.0f, 2.0f,
					ColorUtil.withAlpha(tokens.accent(), 0x55),
					ColorUtil.withAlpha(tokens.accent(), 0x55), 0.0f, 0, 0.0f, 0.0f, 0);
			}
		}
		if (input.composing() && input.preeditSelectionStart() != input.preeditSelectionEnd()) {
			float left = Math.max(textBounds.x(), input.preeditSelectionLeftX());
			float right = Math.min(textBounds.right(), input.preeditSelectionRightX());
			if (right > left) {
				ui.rect(left, textY - 1.0f, right - left, lineHeight + 2.0f, 2.0f,
					ColorUtil.withAlpha(tokens.accentAlt(), 0x66),
					ColorUtil.withAlpha(tokens.accentAlt(), 0x66), 0.0f, 0, 0.0f, 0.0f, 0);
			}
		}

		String visibleText = input.text();
		if (input.composing()) {
			visibleText = visibleText.substring(0, input.compositionStart())
				+ input.preeditText()
				+ visibleText.substring(input.compositionEnd());
		}
		int textColor = tokens.textPrimary();
		if (visibleText.isEmpty() && input.placeholder() != null) {
			visibleText = input.placeholder();
			textColor = tokens.textMuted();
		}
		ui.textMsdf(
			visibleText, textBounds.x() - input.scrollOffset(), textY,
			input.fontSize(), textColor, 0.0f, 1, TextAlign.LEFT, false
		);
		if (input.composing()) {
			float left = Math.max(textBounds.x(), input.preeditSelectionLeftX());
			float right = Math.min(textBounds.right(), input.preeditSelectionRightX());
			if (right > left) {
				ui.rect(left, textY + lineHeight, right - left, 1.0f, 0.0f,
					tokens.accentAlt(), tokens.accentAlt(), 0.0f, 0, 0.0f, 0.0f, 0);
			}
		}
		if (input.focused()) {
			float caretX = input.composing() ? input.preeditCaretX() : input.caretX();
			if (caretX >= textBounds.x() - 1.0f && caretX <= textBounds.right() + 1.0f) {
				ui.rect(caretX, textY - 1.0f, 1.0f, lineHeight + 2.0f, 0.0f,
					tokens.accent(), tokens.accent(), 0.0f, 0, 0.0f, 0.0f, 0);
			}
		}
		ui.popClip();
	}

	private void dropdown(UiRenderer ui, Dropdown dropdown, ThemeTokens tokens) {
		Rect bounds = dropdown.bounds();
		int fill = dropdown.hovered() ? tokens.elevated() : tokens.surfaceAlt();
		int border = dropdown.focused() || dropdown.open() ? tokens.accent() : tokens.border();
		if (!dropdown.enabled()) {
			fill = ColorUtil.withAlpha(fill, 0x70);
			border = ColorUtil.withAlpha(border, 0x80);
		}
		ui.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), tokens.radiusSmall(),
			fill, fill, tokens.borderWidth(), border,
			dropdown.hovered() ? 5.0f : 2.0f, 1.0f, ColorUtil.withAlpha(tokens.shadow(), 0x40));

		float font = tokens.fontSizeBody();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(font);
		float textY = bounds.y() + (bounds.height() - lineHeight) * 0.5f;
		String selected = dropdown.selectedValue();
		ui.textMsdf(
			selected == null ? "Select..." : selected,
			bounds.x() + 9.0f, textY, font,
			selected == null ? tokens.textMuted() : tokens.textPrimary(),
			Math.max(0.0f, bounds.width() - 36.0f), 1, TextAlign.LEFT, true
		);
		ui.textMsdf("v", bounds.right() - 20.0f, textY, font,
			dropdown.focused() || dropdown.open() ? tokens.accent() : tokens.textMuted(),
			14.0f, 1, TextAlign.CENTER, false);
	}

	private void dropdownPopup(UiRenderer ui, Dropdown dropdown, ThemeTokens tokens) {
		Rect bounds = dropdown.popup().bounds();
		float font = tokens.fontSizeBody();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(font);
		int first = dropdown.scrollIndex();
		int count = dropdown.visibleOptionCount();
		for (int row = 0; row < count; row++) {
			int index = first + row;
			if (index >= dropdown.options().size()) {
				break;
			}
			float y = bounds.y() + row * Dropdown.OPTION_HEIGHT;
			if (index == dropdown.selectedIndex()) {
				ui.rect(bounds.x() + 3.0f, y + 2.0f, bounds.width() - 6.0f,
					Dropdown.OPTION_HEIGHT - 4.0f, tokens.radiusSmall(),
					ColorUtil.withAlpha(tokens.accent(), 0x55),
					ColorUtil.withAlpha(tokens.accent(), 0x55),
					0.0f, 0, 0.0f, 0.0f, 0);
			} else if (index == dropdown.highlightedIndex()) {
				ui.rect(bounds.x() + 3.0f, y + 2.0f, bounds.width() - 6.0f,
					Dropdown.OPTION_HEIGHT - 4.0f, tokens.radiusSmall(),
					ColorUtil.withAlpha(tokens.surfaceAlt(), 0xC0),
					ColorUtil.withAlpha(tokens.surfaceAlt(), 0xC0),
					0.0f, 0, 0.0f, 0.0f, 0);
			}
			ui.textMsdf(
				dropdown.options().get(index), bounds.x() + 10.0f,
				y + (Dropdown.OPTION_HEIGHT - lineHeight) * 0.5f,
				font,
				index == dropdown.selectedIndex() ? tokens.accent() : tokens.textPrimary(),
				bounds.width() - 20.0f, 1, TextAlign.LEFT, true
			);
		}
	}
}
