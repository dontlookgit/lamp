package dev.dontlook.lamp.world;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.dontlook.lamp.mixin.RenderTypeAccess;
import dev.dontlook.lamp.ui.render.LampPipelines;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Custom world-space line and quad pipelines shared by the world renderer. */
public final class LampWorldPipelines {
	private static final VertexFormat FORMAT = VertexFormat.builder(0)
		.addAttribute("Position", GpuFormat.RGB32_FLOAT)
		.addAttribute("Color", GpuFormat.RGBA8_UNORM)
		.addAttribute("LineWidth", GpuFormat.R32_FLOAT)
		.build();

	private static final VertexFormat RIBBON_FORMAT = VertexFormat.builder(0)
		.addAttribute("Position", GpuFormat.RGB32_FLOAT)
		.addAttribute("Color", GpuFormat.RGBA8_UNORM)
		.addAttribute("UV0", GpuFormat.RG32_FLOAT)
		.addAttribute("LineWidth", GpuFormat.R32_FLOAT)
		.build();

	private static RenderType depthRibbons;
	private static RenderType overlayRibbons;
	private static RenderType depthQuads;
	private static RenderType overlayQuads;

	private LampWorldPipelines() {
	}

	public static RenderType lines(boolean throughWalls) {
		init();
		return throughWalls ? overlayRibbons : depthRibbons;
	}

	public static RenderType quads(boolean throughWalls) {
		init();
		return throughWalls ? overlayQuads : depthQuads;
	}

	private static void init() {
		if (depthRibbons != null) {
			return;
		}
		depthRibbons = createRibbon("lamp_world_ribbons", PrimitiveTopology.QUADS,
			CompareOp.LESS_THAN_OR_EQUAL, true);
		overlayRibbons = createRibbon("lamp_world_ribbons_through", PrimitiveTopology.QUADS,
			CompareOp.ALWAYS_PASS, false);
		depthQuads = create("lamp_world_quads", PrimitiveTopology.QUADS,
			CompareOp.LESS_THAN_OR_EQUAL, true);
		overlayQuads = create("lamp_world_quads_through", PrimitiveTopology.QUADS,
			CompareOp.ALWAYS_PASS, false);
	}

	private static RenderType create(
		String name, PrimitiveTopology topology, CompareOp depthTest, boolean writeDepth
	) {
		RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
			.withLocation(LampPipelines.id("pipeline/" + name))
			.withVertexShader(LampPipelines.id("core/world_primitive"))
			.withFragmentShader(LampPipelines.id("core/world_primitive"))
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withBindGroupLayout(BindGroupLayouts.FOG)
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withDepthStencilState(new DepthStencilState(depthTest, writeDepth))
			.withPrimitiveTopology(topology)
			.withVertexBinding(0, FORMAT)
			.withCull(false)
			.build();
		RenderSetup setup = RenderSetup.nonOitBuilder(pipeline).createRenderSetup();
		return RenderTypeAccess.lamp$create("lamp:" + name, setup);
	}

	private static RenderType createRibbon(
		String name, PrimitiveTopology topology, CompareOp depthTest, boolean writeDepth
	) {
		RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
			.withLocation(LampPipelines.id("pipeline/" + name))
			.withVertexShader(LampPipelines.id("core/world_ribbon"))
			.withFragmentShader(LampPipelines.id("core/world_ribbon"))
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withBindGroupLayout(BindGroupLayouts.FOG)
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withDepthStencilState(new DepthStencilState(depthTest, writeDepth))
			.withPrimitiveTopology(topology)
			.withVertexBinding(0, RIBBON_FORMAT)
			.withCull(false)
			.build();
		RenderSetup setup = RenderSetup.nonOitBuilder(pipeline).createRenderSetup();
		return RenderTypeAccess.lamp$create("lamp:" + name, setup);
	}
}
