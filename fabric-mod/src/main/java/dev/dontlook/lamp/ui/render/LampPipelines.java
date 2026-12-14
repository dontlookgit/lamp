package dev.dontlook.lamp.ui.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.dontlook.lamp.LampClient;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Pipeline definitions and vertex formats shared by all Lamp 2D rendering.
 *
 * <p>Pipelines are compiled lazily by {@code RenderSystem.getCompiledPipeline}
 * on first use and cached by (pipeline, subpass), so a single static instance
 * per shader program is all we need. They must declare the same default bind
 * groups the GUI pass binds ({@code Projection}, {@code DynamicTransforms}).</p>
 */
public final class LampPipelines {
	/**
	 * Vertex layout for SDF rectangles.
	 *
	 * <p>The {@code BufferBuilder} behind {@code GuiElementRenderState} only
	 * understands the eight vanilla attribute semantics, and each setter writes
	 * a fixed size (e.g. {@code setNormal} writes three packed bytes). We reuse
	 * the semantics with formats that exactly match those writers and map the
	 * locations to our own shader inputs. Keep this order in sync with
	 * {@code sdf_rect.vsh}.</p>
	 */
	public static final VertexFormat SDF_RECT_FORMAT = VertexFormat.builder(0)
		.addAttribute("Position", GpuFormat.RGB32_FLOAT) // 12 bytes
		.addAttribute("Color", GpuFormat.RGBA8_UNORM)   // 4 bytes
		.addAttribute("UV0", GpuFormat.RG32_FLOAT)      // local position, 8 bytes
		.addAttribute("UV3", GpuFormat.RG32_FLOAT)      // half extents, 8 bytes
		.addAttribute("UV1", GpuFormat.RGBA8_UNORM)     // corner radii, 4 bytes
		.addAttribute("UV2", GpuFormat.RGBA8_UNORM)     // blur + mode, 4 bytes
		.addAttribute("LineWidth", GpuFormat.R32_FLOAT) // rounded clip Y, 4 bytes
		.build();

	/** Vertex layout for MSDF glyph quads. */
	public static final VertexFormat MSDF_TEXT_FORMAT = VertexFormat.builder(0)
		.addAttribute("Position", GpuFormat.RGB32_FLOAT) // 12 bytes
		.addAttribute("Color", GpuFormat.RGBA8_UNORM)   // 4 bytes
		.addAttribute("UV0", GpuFormat.RG32_FLOAT)      // atlas uv, 8 bytes
		.addAttribute("UV3", GpuFormat.RG32_FLOAT)      // pixel range, 8 bytes
		.addAttribute("LineWidth", GpuFormat.R32_FLOAT) // rounded clip Y, 4 bytes
		.build();

	private static GuiPipeline sdfRect;
	private static GuiPipeline msdfText;

	private LampPipelines() {
	}

	/** Called once during client init. Cheap and idempotent. */
	public static void init() {
		if (sdfRect == null) {
			RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
				.withLocation(id("pipeline/sdf_rect"))
				.withVertexShader(id("core/sdf_rect"))
				.withFragmentShader(id("core/sdf_rect"))
				.withBindGroupLayout(BindGroupLayouts.PROJECTION)
				.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
				.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
				.withPrimitiveTopology(PrimitiveTopology.QUADS)
				.withVertexBinding(0, SDF_RECT_FORMAT)
				.build();

			sdfRect = GuiPipeline.of(() -> pipeline);
			if (LampClient.LOGGER.isDebugEnabled()) {
				LampClient.LOGGER.debug("Created SDF rect pipeline {}", pipeline.getLocation());
			}
		}

		if (msdfText == null) {
			RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
				.withLocation(id("pipeline/msdf_text"))
				.withVertexShader(id("core/msdf_text"))
				.withFragmentShader(id("core/msdf_text"))
				.withBindGroupLayout(BindGroupLayouts.PROJECTION)
				.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
				.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
				.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
				.withPrimitiveTopology(PrimitiveTopology.QUADS)
				.withVertexBinding(0, MSDF_TEXT_FORMAT)
				.build();

			msdfText = GuiPipeline.of(() -> pipeline);
		}
	}

	public static GuiPipeline sdfRect() {
		init();
		return sdfRect;
	}

	public static GuiPipeline msdfText() {
		init();
		return msdfText;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(LampClient.MOD_ID, path);
	}
}
