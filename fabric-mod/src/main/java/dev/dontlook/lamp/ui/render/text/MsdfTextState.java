package dev.dontlook.lamp.ui.render.text;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dontlook.lamp.ui.core.text.TextQuad;
import dev.dontlook.lamp.ui.render.RoundedClip;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;

/** A reusable batch of consecutive MSDF runs sharing colour, pose and clip. */
public final class MsdfTextState implements GuiElementRenderState {
	private record Run(
		float originX,
		float originY,
		float pixelRange,
		List<TextQuad> quads
	) {
	}

	private final Matrix3x2f pose = new Matrix3x2f();
	private final Vector2f transformed = new Vector2f();
	private final List<Run> runs = new ArrayList<>();
	private GuiPipeline pipeline;
	private TextureSetup texture;
	private ScreenRectangle scissor;
	private ScreenRectangle bounds = new ScreenRectangle(0, 0, 0, 0);
	private int color;
	private float scale = 1.0f;
	private RoundedClip roundedClip;
	private int quadCount;

	public MsdfTextState() {
	}

	public MsdfTextState(
		GuiPipeline pipeline,
		TextureSetup texture,
		Matrix3x2fc pose,
		ScreenRectangle scissor,
		float originX,
		float originY,
		float width,
		float height,
		int color,
		float pixelRange,
		float scale,
		List<TextQuad> quads
	) {
		reset(
			pipeline, texture, pose, scissor,
			originX, originY, width, height,
			color, pixelRange, scale, quads
		);
	}

	public MsdfTextState reset(
		GuiPipeline pipeline,
		TextureSetup texture,
		Matrix3x2fc pose,
		ScreenRectangle scissor,
		float originX,
		float originY,
		float width,
		float height,
		int color,
		float pixelRange,
		float scale,
		List<TextQuad> quads
	) {
		return reset(
			pipeline, texture, pose, scissor,
			originX, originY, width, height,
			color, pixelRange, scale, quads, null
		);
	}

	public MsdfTextState reset(
		GuiPipeline pipeline,
		TextureSetup texture,
		Matrix3x2fc pose,
		ScreenRectangle scissor,
		float originX,
		float originY,
		float width,
		float height,
		int color,
		float pixelRange,
		float scale,
		List<TextQuad> quads,
		RoundedClip roundedClip
	) {
		this.pipeline = pipeline;
		this.texture = texture;
		this.pose.set(pose);
		this.scissor = scissor;
		this.color = color;
		this.scale = Math.max(scale, 0.01f);
		this.roundedClip = roundedClip != null && roundedClip.active() ? roundedClip : null;
		runs.clear();
		quadCount = 0;
		bounds = new ScreenRectangle(0, 0, 0, 0);
		append(originX, originY, width, height, pixelRange, quads);
		return this;
	}

	/**
	 * Appends a consecutive run when it can share this render state's draw.
	 */
	public boolean canAppend(
		GuiPipeline candidatePipeline,
		TextureSetup candidateTexture,
		Matrix3x2fc candidatePose,
		ScreenRectangle candidateScissor,
		int candidateColor,
		float candidateScale,
		RoundedClip candidateClip
	) {
		RoundedClip normalizedClip =
			candidateClip != null && candidateClip.active() ? candidateClip : null;
		return pipeline == candidatePipeline
			&& texture == candidateTexture
			&& pose.equals(candidatePose, 0.000001f)
			&& scissor == candidateScissor
			&& color == candidateColor
			&& Math.abs(scale - candidateScale) <= 0.000001f
			&& roundedClip == normalizedClip;
	}

	public void append(
		float originX,
		float originY,
		float width,
		float height,
		float pixelRange,
		List<TextQuad> quads
	) {
		if (quads == null || quads.isEmpty()) {
			return;
		}
		boolean firstRun = quadCount == 0;
		runs.add(new Run(originX, originY, pixelRange, quads));
		quadCount += quads.size();

		int bx = (int) Math.floor(originX * this.scale);
		int by = (int) Math.floor(originY * this.scale);
		ScreenRectangle next = new ScreenRectangle(
			bx,
			by,
			Math.max((int) Math.ceil(width * this.scale), 0),
			Math.max((int) Math.ceil(height * this.scale), 0)
		);
		if (firstRun) {
			bounds = next;
		} else {
			int left = Math.min(bounds.left(), next.left());
			int top = Math.min(bounds.top(), next.top());
			int right = Math.max(bounds.right(), next.right());
			int bottom = Math.max(bounds.bottom(), next.bottom());
			bounds = new ScreenRectangle(left, top, Math.max(right - left, 0), Math.max(bottom - top, 0));
		}
	}

	public int quadCount() {
		return quadCount;
	}

	@Override
	public void buildVertices(VertexConsumer out) {
		// The rounded-clip attributes are constant for the whole state; pack them once.
		float clipZ = Float.intBitsToFloat(roundedClip == null ? 0 : roundedClip.packedXY());
		float clipRadius = roundedClip == null ? -1.0f : roundedClip.clampedRadius();
		float clipWH = Float.intBitsToFloat(roundedClip == null ? 0 : roundedClip.packedWidthHeight());
		float scale = this.scale;
		for (int r = 0, runCount = runs.size(); r < runCount; r++) {
			Run run = runs.get(r);
			float pixelRange = run.pixelRange();
			float originX = run.originX();
			float originY = run.originY();
			List<TextQuad> quads = run.quads();
			for (int q = 0, quadCount = quads.size(); q < quadCount; q++) {
				TextQuad quad = quads.get(q);
				float x = (originX + quad.x()) * scale;
				float y = (originY + quad.y()) * scale;
				float right = x + quad.width() * scale;
				float bottom = y + quad.height() * scale;

				vertex(out, x, y, quad.u0(), quad.v0(), pixelRange, clipZ, clipRadius, clipWH);
				vertex(out, x, bottom, quad.u0(), quad.v1(), pixelRange, clipZ, clipRadius, clipWH);
				vertex(out, right, bottom, quad.u1(), quad.v1(), pixelRange, clipZ, clipRadius, clipWH);
				vertex(out, right, y, quad.u1(), quad.v0(), pixelRange, clipZ, clipRadius, clipWH);
			}
		}
	}

	private void vertex(
		VertexConsumer out,
		float x, float y,
		float u, float v,
		float pixelRange,
		float clipZ, float clipRadius, float clipWH
	) {
		pose.transformPosition(x, y, transformed);
		out.addVertex(transformed.x, transformed.y, clipZ);
		out.setColor(color);
		out.setUv(u, v);
		out.setUv3(pixelRange, clipRadius);
		out.setLineWidth(clipWH);
	}

	@Override
	public GuiPipeline pipeline() {
		return pipeline;
	}

	@Override
	public TextureSetup textureSetup() {
		return texture;
	}

	@Override
	public ScreenRectangle scissorArea() {
		return scissor;
	}

	@Override
	public ScreenRectangle bounds() {
		return bounds;
	}
}
