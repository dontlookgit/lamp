package dev.dontlook.lamp.ui.render;

import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

import java.util.ArrayList;
import java.util.List;

/**
 * Cached drawing of one window. While the window's revision and everything else
 * its drawing depends on stay equal, the window is composited from
 * {@link #texture} as a single premultiplied quad instead of being laid out,
 * re-emitted and re-tessellated every frame.
 *
 * <p>The surface covers an integer GUI-unit rectangle, so with Minecraft's
 * integer GUI scale every texture texel lands on exactly one framebuffer pixel
 * and no resampling happens when it is composited.</p>
 */
public final class WindowSurface implements AutoCloseable {
	/** Margin around the union of state bounds, for anti-aliased edges. */
	private static final int MARGIN = 2;

	private boolean keyed;
	private long revision;
	private ThemeTokens tokens;
	private float scale;
	private float windowGuiScale;
	private int guiWidth;
	private int guiHeight;

	private final List<GuiElementRenderState> states = new ArrayList<>();
	private int x0;
	private int y0;
	private int x1;
	private int y1;
	private boolean redrawPending;
	private long contentHash;

	GpuTexture texture;
	GpuTextureView textureView;
	int textureWidth;
	int textureHeight;
	Object gpu;
	long lastFrame;

	boolean matches(long revision, ThemeTokens tokens, float scale, float windowGuiScale, int guiWidth, int guiHeight) {
		// A capture whose texture was never drawn must not be reused: its pooled
		// states are recycled two frames later.
		return keyed
			&& !redrawPending
			&& this.revision == revision
			&& this.scale == scale
			&& this.windowGuiScale == windowGuiScale
			&& this.guiWidth == guiWidth
			&& this.guiHeight == guiHeight
			&& (this.tokens == tokens || this.tokens.equals(tokens));
	}

	void store(
		long revision, ThemeTokens tokens, float scale, float windowGuiScale, int guiWidth, int guiHeight,
		List<GuiElementRenderState> captured, boolean hash
	) {
		states.clear();
		states.addAll(captured);

		int left = Integer.MAX_VALUE;
		int top = Integer.MAX_VALUE;
		int right = Integer.MIN_VALUE;
		int bottom = Integer.MIN_VALUE;
		for (int i = 0, n = states.size(); i < n; i++) {
			ScreenRectangle bounds = states.get(i).bounds();
			if (bounds == null || bounds.width() <= 0 || bounds.height() <= 0) {
				continue;
			}
			left = Math.min(left, bounds.left());
			top = Math.min(top, bounds.top());
			right = Math.max(right, bounds.right());
			bottom = Math.max(bottom, bounds.bottom());
		}
		x0 = Math.max(0, left - MARGIN);
		y0 = Math.max(0, top - MARGIN);
		x1 = Math.min(guiWidth, right + MARGIN);
		y1 = Math.min(guiHeight, bottom + MARGIN);

		this.keyed = true;
		this.revision = revision;
		this.tokens = tokens;
		this.scale = scale;
		this.windowGuiScale = windowGuiScale;
		this.guiWidth = guiWidth;
		this.guiHeight = guiHeight;
		this.redrawPending = true;
		this.contentHash = hash ? StateStreamHash.of(states) : 0L;
	}

	/** Forgets the cached drawing; the next frame captures the window again. */
	public void invalidate() {
		keyed = false;
		redrawPending = false;
		states.clear();
	}

	boolean empty() {
		return x1 <= x0 || y1 <= y0;
	}

	public int x0() {
		return x0;
	}

	public int y0() {
		return y0;
	}

	public int x1() {
		return x1;
	}

	public int y1() {
		return y1;
	}

	boolean redrawPending() {
		return redrawPending;
	}

	/** States captured this frame, in submission order; empty once drawn. */
	List<GuiElementRenderState> states() {
		return states;
	}

	void redrawn() {
		redrawPending = false;
		states.clear();
	}

	long contentHash() {
		return contentHash;
	}

	@Override
	public void close() {
		invalidate();
		if (textureView != null) {
			textureView.close();
			textureView = null;
		}
		if (texture != null) {
			texture.close();
			texture = null;
		}
		if (gpu instanceof AutoCloseable closeable) {
			try {
				closeable.close();
			} catch (Exception ignored) {
				// Releasing a GPU buffer cannot fail in a way the caller can act on.
			}
		}
		gpu = null;
		textureWidth = 0;
		textureHeight = 0;
	}
}
