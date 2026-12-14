package dev.dontlook.lamp.ui.render.sprite;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import dev.dontlook.lamp.ui.core.render.SpriteFilter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;

import java.util.OptionalDouble;

/** Texture-manager lookup and cached nearest/linear GUI samplers. */
public final class SpriteTextureSamplers {
	private static GpuSampler nearest;
	private static GpuSampler linear;

	private SpriteTextureSamplers() {
	}

	public static TextureHandle texture(Identifier id) {
		return Minecraft.getInstance().getTextureManager().getTexture(id);
	}

	public static GpuSampler sampler(SpriteFilter filter) {
		if (filter == SpriteFilter.NEAREST) {
			if (nearest == null) {
				nearest = create(FilterMode.NEAREST);
			}
			return nearest;
		}
		if (linear == null) {
			linear = create(FilterMode.LINEAR);
		}
		return linear;
	}

	private static GpuSampler create(FilterMode filter) {
		return RenderSystem.getDevice().createSampler(
			AddressMode.CLAMP_TO_EDGE,
			AddressMode.CLAMP_TO_EDGE,
			filter,
			filter,
			1,
			OptionalDouble.empty()
		);
	}
}
