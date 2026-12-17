package dev.dontlook.lamp.ui.render;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

/** Places one {@link WindowSurface} in the GUI layer stack. */
public record WindowSurfaceRenderState(WindowSurface surface, int x0, int y0, int x1, int y1)
	implements PictureInPictureRenderState {

	WindowSurfaceRenderState(WindowSurface surface) {
		this(surface, surface.x0(), surface.y0(), surface.x1(), surface.y1());
	}

	@Override
	public float scale() {
		return 1.0f;
	}

	@Override
	public ScreenRectangle scissorArea() {
		return null;
	}

	@Override
	public ScreenRectangle bounds() {
		return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, null);
	}
}
