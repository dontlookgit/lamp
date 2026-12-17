package dev.dontlook.lamp.ui.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

import java.util.List;

/**
 * Order-sensitive hash of a list of render states and every vertex attribute
 * they emit. {@link WindowSurface} uses it to prove that a cached window would
 * have been drawn identically ({@code -Dlamp.ui.cache.verify=true}).
 */
final class StateStreamHash implements VertexConsumer {
	private long hash = 0xCBF29CE484222325L;

	static long of(List<GuiElementRenderState> states) {
		StateStreamHash sink = new StateStreamHash();
		for (int i = 0, n = states.size(); i < n; i++) {
			GuiElementRenderState state = states.get(i);
			sink.state(state);
			state.buildVertices(sink);
		}
		return sink.hash;
	}

	private void state(GuiElementRenderState state) {
		mix(state.getClass().getName().hashCode());
		mix(System.identityHashCode(state.pipeline()));
		mix(System.identityHashCode(state.textureSetup()));
		rect(state.scissorArea());
		rect(state.bounds());
	}

	private void rect(ScreenRectangle rect) {
		if (rect == null) {
			mix(-1);
			return;
		}
		mix(rect.left());
		mix(rect.top());
		mix(rect.width());
		mix(rect.height());
	}

	private void mix(long value) {
		hash = (hash ^ value) * 0x100000001B3L;
		hash ^= hash >>> 29;
	}

	private void mixf(float value) {
		mix(Float.floatToRawIntBits(value));
	}

	@Override
	public VertexConsumer addVertex(float x, float y, float z) {
		mix(10);
		mixf(x);
		mixf(y);
		mixf(z);
		return this;
	}

	@Override
	public VertexConsumer setColor(int r, int g, int b, int a) {
		return setColor((a << 24) | (r << 16) | (g << 8) | b);
	}

	@Override
	public VertexConsumer setColor(int argb) {
		mix(11);
		mix(argb);
		return this;
	}

	@Override
	public VertexConsumer setUv(float u, float v) {
		mix(12);
		mixf(u);
		mixf(v);
		return this;
	}

	@Override
	public VertexConsumer setUv1(int u, int v) {
		mix(13);
		mix(u);
		mix(v);
		return this;
	}

	@Override
	public VertexConsumer setUv2(int u, int v) {
		mix(14);
		mix(u);
		mix(v);
		return this;
	}

	@Override
	public VertexConsumer setUv3(float u, float v) {
		mix(15);
		mixf(u);
		mixf(v);
		return this;
	}

	@Override
	public VertexConsumer setNormal(float x, float y, float z) {
		mix(17);
		mixf(x);
		mixf(y);
		mixf(z);
		return this;
	}

	@Override
	public VertexConsumer setLineWidth(float width) {
		mix(16);
		mixf(width);
		return this;
	}
}
