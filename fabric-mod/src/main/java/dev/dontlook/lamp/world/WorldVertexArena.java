package dev.dontlook.lamp.world;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.StagedVertexBuffer;

/**
 * Two-generation staged vertex buffer arena for custom raw world passes.
 *
 * <p>The Fabric custom-geometry path already stages vertices internally. This
 * arena is used when a renderer needs direct {@code RenderPass} submission, so
 * frame N-1 remains alive while frame N is recorded.</p>
 */
public final class WorldVertexArena implements AutoCloseable {
	private final StagedVertexBuffer[] generations = {
		new StagedVertexBuffer(() -> "lamp-world-a", 1 << 20),
		new StagedVertexBuffer(() -> "lamp-world-b", 1 << 20)
	};

	private int active = -1;
	private StagedVertexBuffer.Draw draw;

	public void beginFrame() {
		if (draw != null) {
			generations[active].endDraw();
			draw = null;
		}
		active = active == 0 ? 1 : 0;
	}

	public VertexConsumer beginDraw(VertexFormat format, PrimitiveTopology topology) {
		if (active < 0) {
			throw new IllegalStateException("WorldVertexArena.beginFrame() must run first");
		}
		if (draw != null) {
			generations[active].endDraw();
		}
		draw = generations[active].appendDraw(format, topology);
		return generations[active].getVertexBuilder(draw);
	}

	public void endDrawAndUpload() {
		if (active < 0 || draw == null) {
			return;
		}
		StagedVertexBuffer generation = generations[active];
		generation.endDraw();
		generation.upload();
		draw = null;
	}

	public StagedVertexBuffer.ExecuteInfo executeInfo() {
		if (active < 0 || draw == null) {
			throw new IllegalStateException("No active staged draw");
		}
		return generations[active].getExecuteInfo(draw);
	}

	public void endFrame() {
		endDrawAndUpload();
		if (active >= 0) {
			generations[active].endFrame();
		}
	}

	@Override
	public void close() {
		for (StagedVertexBuffer generation : generations) {
			generation.close();
		}
	}
}
