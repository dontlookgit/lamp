package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.text.MsdfFont;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;

import java.util.ArrayList;
import java.util.List;

/**
 * Records one window's draw calls instead of submitting them. When the window
 * only produced Lamp element states its stream can be drawn into a
 * {@link WindowSurface}; any vanilla call (fill, blit, vanilla text) makes the
 * recording uncacheable and {@link #replay()} submits everything in order.
 */
final class CapturingGuiTarget implements GuiTarget {
	private GuiTarget delegate;
	private final List<Object> ops = new ArrayList<>();
	private final List<GuiElementRenderState> states = new ArrayList<>();
	private boolean vanilla;

	void begin(GuiTarget target) {
		delegate = target;
		ops.clear();
		states.clear();
		vanilla = false;
	}

	GuiTarget delegate() {
		return delegate;
	}

	/** True when only Lamp element states were recorded. */
	boolean cacheable() {
		return !vanilla;
	}

	List<GuiElementRenderState> states() {
		return states;
	}

	void replay() {
		for (int i = 0, n = ops.size(); i < n; i++) {
			Object op = ops.get(i);
			if (op instanceof GuiElementRenderState state) {
				delegate.addGuiElement(state);
			} else {
				((Runnable) op).run();
			}
		}
		clear();
	}

	void clear() {
		ops.clear();
		states.clear();
	}

	@Override
	public GuiGraphicsExtractor graphics() {
		return delegate.graphics();
	}

	@Override
	public int guiWidth() {
		return delegate.guiWidth();
	}

	@Override
	public int guiHeight() {
		return delegate.guiHeight();
	}

	@Override
	public float windowGuiScale() {
		return delegate.windowGuiScale();
	}

	@Override
	public Matrix3x2fc pose() {
		return delegate.pose();
	}

	@Override
	public void addGuiElement(GuiElementRenderState state) {
		ops.add(state);
		states.add(state);
	}

	@Override
	public void addWindowSurface(WindowSurface surface) {
		vanilla = true;
		ops.add((Runnable) () -> delegate.addWindowSurface(surface));
	}

	@Override
	public void enableScissor(int left, int top, int right, int bottom) {
		ops.add((Runnable) () -> delegate.enableScissor(left, top, right, bottom));
	}

	@Override
	public void disableScissor() {
		ops.add((Runnable) delegate::disableScissor);
	}

	@Override
	public void fill(int x0, int y0, int x1, int y1, int argb) {
		vanilla = true;
		ops.add((Runnable) () -> delegate.fill(x0, y0, x1, y1, argb));
	}

	@Override
	public void vanillaText(String value, int x, int y, int argb) {
		vanilla = true;
		ops.add((Runnable) () -> delegate.vanillaText(value, x, y, argb));
	}

	@Override
	public void blit(Identifier texture, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
		vanilla = true;
		ops.add((Runnable) () -> delegate.blit(texture, x0, y0, x1, y1, u0, u1, v0, v1));
	}

	@Override
	public void blitSkin(SpriteSkin skin, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
		vanilla = true;
		ops.add((Runnable) () -> delegate.blitSkin(skin, x0, y0, x1, y1, u0, u1, v0, v1));
	}

	@Override
	public MsdfFont font() {
		return delegate.font();
	}

	@Override
	public TextureSetup fontTexture() {
		return delegate.fontTexture();
	}

	@Override
	public GuiPipeline sdfPipeline() {
		return delegate.sdfPipeline();
	}

	@Override
	public GuiPipeline textPipeline() {
		return delegate.textPipeline();
	}
}
