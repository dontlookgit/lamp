package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.mixin.GuiGraphicsExtractorAccess;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.text.MsdfFont;
import dev.dontlook.lamp.ui.render.sprite.SpriteTextureSamplers;
import dev.dontlook.lamp.ui.render.text.LampFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;

/** The in-game {@link GuiTarget}: forwards to the frame's {@link GuiGraphicsExtractor}. */
final class GraphicsGuiTarget implements GuiTarget {
	private final GuiGraphicsExtractor graphics;
	private final GuiGraphicsExtractorAccess access;

	GraphicsGuiTarget(GuiGraphicsExtractor graphics) {
		this.graphics = graphics;
		this.access = (GuiGraphicsExtractorAccess) graphics;
	}

	@Override
	public GuiGraphicsExtractor graphics() {
		return graphics;
	}

	@Override
	public int guiWidth() {
		return graphics.guiWidth();
	}

	@Override
	public int guiHeight() {
		return graphics.guiHeight();
	}

	@Override
	public float windowGuiScale() {
		return Minecraft.getInstance().getWindow().getGuiScale();
	}

	@Override
	public Matrix3x2fc pose() {
		return graphics.pose();
	}

	@Override
	public void addGuiElement(GuiElementRenderState state) {
		access.lamp$getGuiRenderState().addGuiElement(state);
	}

	@Override
	public void addWindowSurface(WindowSurface surface) {
		access.lamp$getGuiRenderState().addPicturesInPictureState(new WindowSurfaceRenderState(surface));
	}

	@Override
	public void enableScissor(int left, int top, int right, int bottom) {
		graphics.enableScissor(left, top, right, bottom);
	}

	@Override
	public void disableScissor() {
		graphics.disableScissor();
	}

	@Override
	public void fill(int x0, int y0, int x1, int y1, int argb) {
		graphics.fill(x0, y0, x1, y1, argb);
	}

	@Override
	public void vanillaText(String value, int x, int y, int argb) {
		graphics.text(Minecraft.getInstance().font, value, x, y, argb);
	}

	@Override
	public void blit(Identifier texture, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
		graphics.blit(texture, x0, y0, x1, y1, u0, u1, v0, v1);
	}

	@Override
	public void blitSkin(SpriteSkin skin, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
		Identifier texture = Identifier.parse(skin.texture());
		var handle = SpriteTextureSamplers.texture(texture);
		graphics.blit(
			handle.textureView(), SpriteTextureSamplers.sampler(skin.filter()),
			x0, y0, x1, y1, u0, u1, v0, v1
		);
	}

	@Override
	public MsdfFont font() {
		return LampFont.ensureLoaded() ? LampFont.font() : null;
	}

	@Override
	public TextureSetup fontTexture() {
		return LampFont.textureSetup();
	}

	@Override
	public GuiPipeline sdfPipeline() {
		return LampPipelines.sdfRect();
	}

	@Override
	public GuiPipeline textPipeline() {
		return LampPipelines.msdfText();
	}
}
