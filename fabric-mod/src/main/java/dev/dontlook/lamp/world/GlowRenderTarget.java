package dev.dontlook.lamp.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.RenderTargetDescriptor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.joml.Vector4f;

/**
 * Resizable offscreen color/depth target for silhouette and blur passes.
 *
 * <p>Used by the offscreen bounding-box silhouette, blur scratch and composite
 * passes in {@link EntityGlowPostProcessor}. Model-state silhouettes can replace
 * the fallback geometry without changing this attachment lifecycle.</p>
 */
public final class GlowRenderTarget implements AutoCloseable {
	private static final RenderTargetDescriptor.TextureProperties COLOR =
		new RenderTargetDescriptor.TextureProperties(new Vector4f(0, 0, 0, 0), GpuFormat.RGBA8_UNORM);

	private int width;
	private int height;
	private RenderTarget target;

	public void ensureSize(int newWidth, int newHeight) {
		int clampedWidth = Math.max(newWidth, 1);
		int clampedHeight = Math.max(newHeight, 1);
		if (target != null && width == clampedWidth && height == clampedHeight) {
			return;
		}
		close();
		width = clampedWidth;
		height = clampedHeight;
		target = new RenderTargetDescriptor(
			width, height, COLOR, RenderTargetDescriptor.TextureProperties.DEFAULT_DEPTH
		).allocate();
	}

	public boolean ready() {
		return target != null;
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	public RenderTarget target() {
		if (target == null) {
			throw new IllegalStateException("Glow render target has not been sized");
		}
		return target;
	}

	public GpuTextureView colorView() {
		return target().getColorTextureView();
	}

	public GpuTextureView depthView() {
		return target().getDepthTextureView();
	}

	public void clear() {
		if (target == null) {
			return;
		}
		CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
		RenderPassLayout layout = RenderPassLayout.simple("lamp_glow_clear", GpuFormat.RGBA8_UNORM, 1);
		try (RenderPass pass = encoder.createRenderPass(
			() -> "lamp glow clear",
			layout,
			target.getColorTextureView(),
			java.util.Optional.of(new Vector4f(0.0f))
		)) {
			// Attachment clear is the only operation.
		}
		encoder.submit();
	}

	@Override
	public void close() {
		if (target != null) {
			target.destroyBuffers();
			target = null;
		}
	}
}
