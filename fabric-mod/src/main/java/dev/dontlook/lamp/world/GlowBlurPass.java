package dev.dontlook.lamp.world;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.dontlook.lamp.mixin.RenderTypeAccess;
import dev.dontlook.lamp.ui.render.LampPipelines;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.Optional;
import java.util.OptionalDouble;

/** Two-pass horizontal/vertical Kawase-style blur for glow silhouettes. */
public final class GlowBlurPass {
	private static final RenderPassLayout LAYOUT =
		RenderPassLayout.simple("lamp_glow_blur", com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, 1);

	private static RenderPipeline horizontal;
	private static RenderPipeline vertical;
	private static RenderType horizontalType;
	private static RenderType verticalType;
	private static GpuSampler sampler;

	private GlowBlurPass() {
	}

	public static void blur(
		GpuTextureView source,
		GlowRenderTarget scratch,
		GlowRenderTarget destination
	) {
		init();
		int width = source.getWidth(0);
		int height = source.getHeight(0);
		scratch.ensureSize(width, height);
		destination.ensureSize(width, height);

		CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
		run(encoder, horizontal, source, scratch.colorView(), width, height);
		run(encoder, vertical, scratch.colorView(), destination.colorView(), width, height);
		encoder.submit();
	}

	public static void validatePipelines() {
		init();
		horizontalType.prepare();
		verticalType.prepare();
	}

	private static void run(
		CommandEncoder encoder,
		RenderPipeline pipeline,
		GpuTextureView source,
		GpuTextureView destination,
		int width,
		int height
	) {
		try (RenderPass pass = encoder.createRenderPass(
			() -> "lamp glow blur",
			LAYOUT,
			destination,
			Optional.empty()
		)) {
			pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, LAYOUT.subpass(0)));
			pass.setUniform("InSampler", source, sampler);
			pass.setViewport(0, 0, width, height);
			pass.draw(3, 1, 0, 0);
		}
	}

	private static void init() {
		if (horizontal != null) {
			return;
		}
		horizontal = pipeline("lamp/glow_horizontal", true);
		vertical = pipeline("lamp/glow_vertical", false);
		horizontalType = RenderTypeAccess.lamp$create(
			"lamp:glow_horizontal",
			RenderSetup.nonOitBuilder(horizontal).createRenderSetup()
		);
		verticalType = RenderTypeAccess.lamp$create(
			"lamp:glow_vertical",
			RenderSetup.nonOitBuilder(vertical).createRenderSetup()
		);
		GpuDevice device = RenderSystem.getDevice();
		sampler = device.createSampler(
			AddressMode.CLAMP_TO_EDGE,
			AddressMode.CLAMP_TO_EDGE,
			FilterMode.LINEAR,
			FilterMode.LINEAR,
			1,
			OptionalDouble.empty()
		);
	}

	private static RenderPipeline pipeline(String name, boolean horizontalPass) {
		RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
			.withLocation(LampPipelines.id("pipeline/" + name.substring(name.indexOf('/') + 1)))
			.withVertexShader(LampPipelines.id("core/glow_blur"))
			.withFragmentShader(LampPipelines.id("core/glow_blur"))
			.withBindGroupLayout(BindGroupLayouts.GLOBALS)
			.withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withPrimitiveTopology(PrimitiveTopology.TRIANGLES);
		if (horizontalPass) {
			builder.withShaderDefine("HORIZONTAL");
		}
		return builder.build();
	}
}
