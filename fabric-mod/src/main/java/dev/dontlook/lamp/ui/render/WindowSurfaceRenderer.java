package dev.dontlook.lamp.ui.render;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Draws a {@link WindowSurface}'s captured states into its texture when they
 * changed, then composites the texture as one premultiplied-alpha quad.
 *
 * <p>The states are drawn with their own pipelines through the same GUI
 * projection and transform conventions {@code GuiRenderer} uses, translated
 * so the surface's top-left GUI unit is the texture origin. Vertex positions
 * stay in screen GUI units, so the shaders' absolute rounded-clip maths is
 * unchanged. Drawing translucent states over a cleared texture with the GUI's
 * translucent blend leaves premultiplied colour in the texture, and the
 * premultiplied composite reproduces direct drawing up to 8-bit rounding.</p>
 */
public final class WindowSurfaceRenderer extends PictureInPictureRenderer<WindowSurfaceRenderState> {
	private static final int TEXTURE_USAGE =
		GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT;
	private static final Vector4f CLEAR = new Vector4f(0.0f);

	private static StagedVertexBuffer vertexBuffer;

	private record Draw(
		StagedVertexBuffer.Draw draw, RenderPipeline pipeline, TextureSetup textureSetup, ScreenRectangle scissor
	) {
	}

	private static final class SurfaceGpu implements AutoCloseable {
		final Projection projection = new Projection();
		final ProjectionMatrixBuffer projectionBuffer = new ProjectionMatrixBuffer("Lamp window surface");

		@Override
		public void close() {
			projectionBuffer.close();
		}
	}

	@Override
	public void prepare(
		WindowSurfaceRenderState state, GuiRenderState guiRenderState,
		FeatureRenderDispatcher featureRenderDispatcher, int guiScale
	) {
		WindowSurface surface = state.surface();
		if (surface.redrawPending()) {
			redraw(surface, guiScale);
		}
		if (surface.textureView == null) {
			return;
		}
		guiRenderState.addBlitToCurrentLayer(new BlitRenderState(
			GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
			TextureSetup.singleTexture(
				surface.textureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)
			),
			state.pose(),
			state.x0(), state.y0(), state.x1(), state.y1(),
			0.0f, 1.0f, 1.0f, 0.0f,
			-1,
			null,
			null
		));
	}

	private static void redraw(WindowSurface surface, int guiScale) {
		int x0 = surface.x0();
		int y0 = surface.y0();
		int widthGui = surface.x1() - x0;
		int heightGui = surface.y1() - y0;
		if (widthGui <= 0 || heightGui <= 0) {
			surface.redrawn();
			return;
		}
		int width = widthGui * guiScale;
		int height = heightGui * guiScale;
		GpuDevice device = RenderSystem.getDevice();
		ensureTexture(surface, device, width, height);
		SurfaceGpu gpu = surface.gpu instanceof SurfaceGpu existing ? existing : new SurfaceGpu();
		surface.gpu = gpu;

		if (vertexBuffer == null) {
			vertexBuffer = new StagedVertexBuffer(() -> "Lamp window surface vertices", 262144);
		}
		List<Draw> draws = new ArrayList<>();
		Draw previous = null;
		List<GuiElementRenderState> states = surface.states();
		for (int i = 0, n = states.size(); i < n; i++) {
			GuiElementRenderState element = states.get(i);
			RenderPipeline pipeline = element.pipeline().pipeline();
			TextureSetup textureSetup = element.textureSetup();
			ScreenRectangle scissor = element.scissorArea();
			if (previous == null
				|| previous.pipeline() != pipeline
				|| !Objects.equals(previous.scissor(), scissor)
				|| !textureSetup.equals(previous.textureSetup())) {
				previous = new Draw(
					vertexBuffer.appendDraw(pipeline.getVertexFormatBinding(0), pipeline.getPrimitiveTopology()),
					pipeline, textureSetup, scissor
				);
				draws.add(previous);
			}
			element.buildVertices(vertexBuffer.getVertexBuilder(previous.draw()));
		}
		for (Draw draw : draws) {
			vertexBuffer.requestIndexCount(draw.draw());
		}
		vertexBuffer.upload();
		RenderSystem.resizeAllAutoStorageIndexBuffers();

		GpuBufferSlice previousProjection = RenderSystem.getProjectionMatrixBuffer();
		ProjectionType previousType = RenderSystem.getProjectionType();
		gpu.projection.setupOrtho(1000.0f, 11000.0f, widthGui, heightGui, true);
		RenderSystem.setProjectionMatrix(gpu.projectionBuffer.getBuffer(gpu.projection), ProjectionType.ORTHOGRAPHIC);
		GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
			.writeTransform(new Matrix4f().setTranslation(-x0, -y0, -11000.0f));

		try (RenderPass pass = device.createCommandEncoder().createRenderPass(
			() -> "Lamp window surface",
			RenderPassLayouts.COLOR_ONLY,
			surface.textureView,
			Optional.of(CLEAR)
		)) {
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("DynamicTransforms", transforms);
			for (Draw draw : draws) {
				execute(draw, pass, x0, y0, guiScale, width, height);
			}
		}

		vertexBuffer.endDraw();
		vertexBuffer.endFrame();
		if (previousProjection != null) {
			RenderSystem.setProjectionMatrix(previousProjection, previousType);
		}
		surface.redrawn();
	}

	private static void ensureTexture(WindowSurface surface, GpuDevice device, int width, int height) {
		if (surface.texture != null && surface.textureWidth == width && surface.textureHeight == height) {
			return;
		}
		if (surface.textureView != null) {
			surface.textureView.close();
		}
		if (surface.texture != null) {
			surface.texture.close();
		}
		surface.texture = device.createTexture(
			() -> "Lamp window surface", TEXTURE_USAGE, GpuFormat.RGBA8_UNORM, width, height, 1, 1
		);
		surface.textureView = device.createTextureView(surface.texture);
		surface.textureWidth = width;
		surface.textureHeight = height;
	}

	private static void execute(Draw draw, RenderPass pass, int x0, int y0, int guiScale, int width, int height) {
		StagedVertexBuffer.ExecuteInfo info = vertexBuffer.getExecuteInfo(draw.draw());
		if (info == null) {
			return;
		}
		ScreenRectangle scissor = draw.scissor();
		if (scissor != null) {
			int left = Math.max(0, (scissor.left() - x0) * guiScale);
			int top = Math.max(0, (scissor.top() - y0) * guiScale);
			int right = Math.min((scissor.right() - x0) * guiScale, width);
			int bottom = Math.min((scissor.bottom() - y0) * guiScale, height);
			if (right <= left || bottom <= top) {
				return;
			}
			pass.enableScissor(left, height - bottom, right - left, bottom - top);
		} else {
			pass.disableScissor();
		}
		pass.setPipeline(RenderSystem.getCompiledPipeline(draw.pipeline(), pass.activeSubpass()));
		pass.setVertexBuffer(0, info.vertexBuffer().slice());
		TextureSetup textures = draw.textureSetup();
		if (textures.texure0() != null) {
			pass.setUniform("Sampler0", textures.texure0(), textures.sampler0());
		}
		if (textures.texure1() != null) {
			pass.setUniform("Sampler1", textures.texure1(), textures.sampler1());
		}
		if (textures.texure2() != null) {
			pass.setUniform("Sampler2", textures.texure2(), textures.sampler2());
		}
		pass.setIndexBuffer(info.indexBuffer(), info.indexType());
		pass.drawIndexed(info.indexCount(), 1, info.firstIndex(), info.baseVertex(), 0);
	}

	@Override
	public Class<WindowSurfaceRenderState> getRenderStateClass() {
		return WindowSurfaceRenderState.class;
	}

	@Override
	protected void renderToTexture(
		WindowSurfaceRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector
	) {
		// prepare() draws GUI element states directly; there are no world features.
	}

	@Override
	protected String getTextureLabel() {
		return "Lamp window surface";
	}
}
