package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.text.MsdfFont;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;

/**
 * Everything {@link UiRenderer} needs from the game for one extraction frame.
 * Production code wraps a {@link GuiGraphicsExtractor}; the frame benchmark in
 * the test source set supplies a recording target so the exact render path can
 * run without a Minecraft instance or GPU.
 */
interface GuiTarget {
	/** The wrapped extractor, or {@code null} for headless targets. */
	GuiGraphicsExtractor graphics();

	int guiWidth();

	int guiHeight();

	/** Window GUI scale (pixels per GUI unit) used for MSDF pixel range. */
	float windowGuiScale();

	Matrix3x2fc pose();

	void addGuiElement(GuiElementRenderState state);

	/**
	 * Composites a cached window drawing. If {@link WindowSurface#redrawPending()}
	 * is set its captured states must be drawn into the surface first.
	 */
	void addWindowSurface(WindowSurface surface);

	void enableScissor(int left, int top, int right, int bottom);

	void disableScissor();

	void fill(int x0, int y0, int x1, int y1, int argb);

	void vanillaText(String value, int x, int y, int argb);

	void blit(Identifier texture, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1);

	void blitSkin(SpriteSkin skin, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1);

	/** MSDF font, or {@code null} when it could not be loaded. */
	MsdfFont font();

	TextureSetup fontTexture();

	GuiPipeline sdfPipeline();

	GuiPipeline textPipeline();
}
