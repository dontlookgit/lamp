package dev.dontlook.lamp.ui.spike;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.render.SpriteRegion;
import dev.dontlook.lamp.ui.core.text.TextAlign;
import dev.dontlook.lamp.ui.core.theme.Themes;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import dev.dontlook.lamp.ui.render.UiRenderer;
import dev.dontlook.lamp.world.LampWorldPipelines;
import dev.dontlook.lamp.LampClient;
import dev.dontlook.lamp.world.GlowBlurPass;
import dev.dontlook.lamp.world.EntityGlowPostProcessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Rendering verification screen: custom RenderPipeline + GuiElementRenderState,
 * SDF rounded rectangles, nested scissor, vanilla layering, and MSDF text.
 */
public final class SpikeScreen extends Screen {
	private static final int BG = 0xFF0B0C10;
	private static final int PANEL_TOP = 0xFF1A1F2E;
	private static final int PANEL_BOTTOM = 0xFF10131C;
	private static final int PANEL_BORDER = 0xFF2E3550;
	private static final int TEXT = 0xFFE6EAF5;
	private static final int MUTED = 0xFF8A93A8;
	private static final int ACCENT = 0xFF6C8CFF;
	private static final int ACCENT_2 = 0xFF48D6C0;
	private static final Identifier WIDGET_SHEET = Identifier.fromNamespaceAndPath(
		LampClient.MOD_ID, "textures/gui/widgets.png"
	);
	private static final SpriteRegion BUTTON_SPRITE = SpriteRegion.cell(96, 32, 32, 32, 0, 0);
	private static final SpriteRegion CHECK_SPRITE = SpriteRegion.cell(96, 32, 32, 32, 2, 0);

	private static String backend;
	private static final float USER_SCALE = readScale();

	private static float readScale() {
		String value = System.getenv("LAMP_UI_SCALE");
		if (value == null || value.isBlank()) {
			return 1.0f;
		}
		try {
			return Math.clamp(Float.parseFloat(value.trim()), 0.5f, 3.0f);
		} catch (NumberFormatException ignored) {
			return 1.0f;
		}
	}

	public SpikeScreen() {
		super(Component.literal("Lamp SDF Spike"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (System.getenv("LAMP_WORLD_SHADER_TEST") != null) {
			LampWorldPipelines.lines(false).prepare();
			LampWorldPipelines.lines(true).prepare();
			LampWorldPipelines.quads(false).prepare();
			LampWorldPipelines.quads(true).prepare();
			GlowBlurPass.validatePipelines();
			EntityGlowPostProcessor.validatePipelines();
		}
		UiRenderer.beginFrame();
		UiRenderer ui = new UiRenderer(graphics, USER_SCALE);
		ui.background(BG);

		if (ui.height() < 340) {
			ui.textMsdfWithShadow("Lamp", 20, 20, 40.0f, TEXT, 0xB0000000, 2.0f, 3.0f);
			ui.textMsdf("UI scale " + USER_SCALE, 20, 74, 12.0f, ACCENT_2);
			ui.rect(20, 98, ui.width() - 40, 72, 12.0f,
				0xFF151A26, 0xFF0F131C, 1.0f, PANEL_BORDER,
				0.0f, 0.0f, 0);
			ui.textMsdf("Sharp text at any DPI, independent of the vanilla GUI scale.",
				34, 116, 11.0f, TEXT, ui.width() - 68, 2, TextAlign.LEFT, false);
			ToggleSwitch compactToggle = new ToggleSwitch("spike.compact", "DPI toggle", true);
			compactToggle.arrange(Rect.of(20, 186, Math.min(180, ui.width() - 40), 24));
			ui.toggleSwitch(compactToggle, Themes.defaultTheme().tokens());
			Slider compactSlider = new Slider("spike.compact_slider", "DPI slider", 0, 100, 1, 72);
			compactSlider.arrange(Rect.of(20, 218, Math.min(220, ui.width() - 40), 34));
			ui.slider(compactSlider, Themes.defaultTheme().tokens());
			ui.text("backend: " + backend(), 12, ui.height() - 16, MUTED);
			UiRenderer.endFrame();
			return;
		}

		int panelX = 40;
		int panelY = 24;
		int panelW = Math.min(420, ui.width() - 80);
		int panelH = 360;

		ui.rect(panelX, panelY, panelW, panelH, 18.0f,
			PANEL_TOP, PANEL_BOTTOM, 1.0f, PANEL_BORDER,
			26.0f, 12.0f, 0xB0000000);

		ui.text("Lamp - SDF + MSDF spike", panelX + 20, panelY + 14, TEXT);
		ui.text("custom RenderPipeline + GuiElementRenderState", panelX + 20, panelY + 28, MUTED);

		int innerX = panelX + 20;
		int rowY = panelY + 48;
		int gap = 12;
		int cardW = Math.min(116, (panelW - 40 - gap * 2) / 3);
		int cardH = 72;

		// 1) Uniform radius, vertical gradient, hairline border.
		ui.rect(innerX, rowY, cardW, cardH, 8.0f,
			0xFF2B3350, 0xFF171B28, 1.0f, 0xFF3A4468,
			10.0f, 6.0f, 0x88000000);
		ui.text("r = 8", innerX + 10, rowY + cardH - 16, MUTED);

		// 2) Large radius with accent border.
		ui.rect(innerX + cardW + gap, rowY, cardW, cardH, 28.0f,
			0xFF1E2B3A, 0xFF10161F, 1.5f, ACCENT_2,
			14.0f, 8.0f, 0x99000000);
		ui.text("r = 28", innerX + 10 + cardW + gap, rowY + cardH - 16, MUTED);

		// 3) Independent per-corner radii.
		ui.rect(innerX + (cardW + gap) * 2, rowY, cardW, cardH,
			4.0f, 30.0f, 4.0f, 30.0f,
			0xFF31223A, 0xFF1A1220, 1.0f, 0xFF63436F,
			12.0f, 0.0f, 6.0f, 0x99000000);
		ui.text("per-corner", innerX + 10 + (cardW + gap) * 2, rowY + cardH - 16, MUTED);

		// Theme-aware animated widget primitives.
		int pillY = rowY + cardH + 14;
		ToggleSwitch enabled = new ToggleSwitch("spike.enabled", "Enabled", true);
		enabled.arrange(Rect.of(innerX, pillY, 118, 24));
		ui.toggleSwitch(enabled, Themes.defaultTheme().tokens());

		ToggleSwitch disabled = new ToggleSwitch("spike.disabled", "Disabled", false);
		disabled.arrange(Rect.of(innerX, pillY + 28, 118, 24));
		ui.toggleSwitch(disabled, Themes.defaultTheme().tokens());

		// MSDF typography card to the right of the pill.
		int textX = innerX + 130;
		int textY = pillY - 4;
		int textW = panelW - 40 - 130;
		ui.rect(textX - 8, textY - 4, textW + 16, 62, 10.0f,
			0xFF121722, 0xFF0F131C, 0.0f, 0, 0.0f, 0.0f, 0);
		ui.textMsdf("MSDF 18", textX, textY, 18.0f, TEXT);
		ui.textMsdf("sharp at any scale", textX, textY + 25, 11.0f, MUTED);
		ui.textMsdf("Ellipsis truncates a deliberately long line of text", textX, textY + 40, 10.0f, ACCENT_2,
			textW - 20, 1, TextAlign.LEFT, true);

		Slider volume = new Slider("spike.volume", "Volume", 0, 100, 1, 72);
		volume.arrange(Rect.of(innerX, pillY + 60, panelW - 40, 34));
		ui.slider(volume, Themes.defaultTheme().tokens());

		// Large-scale typography and wrapping outside the panel.
		int infoX = panelX + panelW + 32;
		int infoY = 40;
		ui.textMsdfWithShadow("Lamp", infoX, infoY, 48.0f, TEXT, 0xB0000000, 2.5f, 3.5f);
		ui.textMsdf("MSDF typography", infoX, infoY + 58, 14.0f, ACCENT_2);
		ui.textMsdf("9 / 11 / 18 / 48 px", infoX, infoY + 78, 9.0f, MUTED);
		ui.textMsdf(
			"The quick brown fox jumps over the lazy dog. Wrapping, kerning, and alignment are computed in pure Java, then rasterised through one atlas.",
			infoX, infoY + 96, 11.0f, TEXT, 250.0f, 4, TextAlign.LEFT, true
		);
		ui.textMsdf("right aligned", infoX, infoY + 190, 11.0f, MUTED, 250.0f, 1, TextAlign.RIGHT, false);

		ui.nineSlice(WIDGET_SHEET, BUTTON_SPRITE, Insets.all(6.0f),
			infoX, infoY + 220, 220.0f, 34.0f);
		ui.textMsdf("PNG nine-slice", infoX + 12, infoY + 229, 11.0f, TEXT);
		ui.sprite(WIDGET_SHEET, CHECK_SPRITE, infoX + 238, infoY + 260, 24.0f, 24.0f);
		ui.textMsdf("sprite-sheet region", infoX, infoY + 270, 10.0f, ACCENT_2);

		// Scissor stack: content must not bleed outside this strip.
		int clipX = innerX;
		int clipY = pillY + 100;
		int clipW = panelW - 40;
		int clipH = 30;
		ui.pushClip(clipX, clipY, clipX + clipW, clipY + clipH);
		for (int i = 0; i < 14; i++) {
			int color = (i % 2 == 0) ? 0xFF5E7BFF : 0xFF3AD0BE;
			ui.rect(clipX - 10 + i * 26, clipY - 12, 18, clipH + 24, 6.0f,
				color, color, 0.0f, 0,
				0.0f, 0.0f, 0);
		}
		ui.popClip();
		ui.text("scissor: bars clipped to the strip", clipX, clipY + clipH + 4, MUTED);

		// Border widths: sub-pixel, 1px, 2px. Also checks layering vs vanilla fill.
		int borderY = clipY + clipH + 22;
		float[] widths = {0.5f, 1.0f, 2.0f};
		for (int i = 0; i < widths.length; i++) {
			ui.rect(clipX + i * 82, borderY, 66, 28, 10.0f,
				0xFF151A26, 0xFF0F131C, widths[i], ACCENT,
				0.0f, 0.0f, 0);
		}

		graphics.fill(clipX + 290, borderY + 4, clipX + 344, borderY + 24, 0xFFFF3355);
		ui.rect(clipX + 290, borderY + 4, 54, 20, 4.0f,
			0xCCFFFFFF, 0xCCDDE3F5, 0.0f, 0,
			0.0f, 0.0f, 0);

		ui.text("backend: " + backend(), 12, ui.height() - 16, MUTED);
		UiRenderer.endFrame();
	}

	private static String backend() {
		if (backend == null) {
			try {
				var info = RenderSystem.getDevice().getDeviceInfo();
				backend = info.backendName() + " | " + info.name();
			} catch (Throwable t) {
				backend = "unknown";
			}
		}
		return backend;
	}
}
