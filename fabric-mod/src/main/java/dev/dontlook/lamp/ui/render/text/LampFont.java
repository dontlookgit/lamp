package dev.dontlook.lamp.ui.render.text;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.dontlook.lamp.LampClient;
import dev.dontlook.lamp.ui.core.text.MsdfFont;
import dev.dontlook.lamp.ui.render.LampPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.BufferedReader;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;

/**
 * Lazily loads the Noto Sans MSDF atlas from the mod resources into a
 * Renderpearl {@link GpuTexture}, plus the sampler used by the glyph pipeline.
 */
public final class LampFont {
	private static final Identifier ATLAS_JSON = LampPipelines.id("font/noto_sans.json");
	private static final Identifier ATLAS_PNG = LampPipelines.id("font/noto_sans.png");

	private static MsdfFont font;
	private static GpuTexture texture;
	private static GpuTextureView view;
	private static GpuSampler sampler;
	private static TextureSetup textureSetup;
	private static boolean failed;

	private LampFont() {
	}

	public static synchronized boolean ensureLoaded() {
		if (font != null) {
			return true;
		}
		if (failed) {
			return false;
		}
		try {
			load();
			LampClient.LOGGER.info(
				"Loaded MSDF font '{}' ({}x{}, {} glyphs)",
				font.name(), font.atlasWidth(), font.atlasHeight(), font.glyphCount()
			);
			return true;
		} catch (Throwable throwable) {
			failed = true;
			LampClient.LOGGER.error("Failed to load the MSDF font atlas; falling back to vanilla text", throwable);
			return false;
		}
	}

	private static void load() throws Exception {
		Minecraft minecraft = Minecraft.getInstance();
		ResourceManager resources = minecraft.getResourceManager();

		try (BufferedReader reader = resources.openAsReader(ATLAS_JSON)) {
			font = MsdfFont.parse(reader);
		}

		NativeImage source;
		try (InputStream stream = resources.open(ATLAS_PNG)) {
			source = NativeImage.read(stream);
		}
		NativeImage image = source;
		try {
			if (source.format() != NativeImage.Format.RGBA) {
				image = new NativeImage(NativeImage.Format.RGBA, source.getWidth(), source.getHeight(), false);
				image.copyFrom(source);
			}

			GpuDevice device = RenderSystem.getDevice();
			texture = device.createTexture(
				"lamp/font/noto_sans",
				GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
				GpuFormat.RGBA8_UNORM,
				image.getWidth(),
				image.getHeight(),
				1,
				1
			);

			ByteBuffer pixels = image.getPixelBytes();
			pixels.rewind();

			CommandEncoder encoder = device.createCommandEncoder();
			encoder.writeToTexture(texture, pixels, 0, 0, 0, 0, image.getWidth(), image.getHeight());
			encoder.submit();

			view = device.createTextureView(texture);
			sampler = device.createSampler(
				AddressMode.CLAMP_TO_EDGE,
				AddressMode.CLAMP_TO_EDGE,
				FilterMode.LINEAR,
				FilterMode.LINEAR,
				1,
				OptionalDouble.empty()
			);
			textureSetup = TextureSetup.singleTexture(view, sampler);
		} finally {
			if (image != source) {
				image.close();
			}
			source.close();
		}
	}

	public static MsdfFont font() {
		ensureLoaded();
		return font;
	}

	public static TextureSetup textureSetup() {
		ensureLoaded();
		return textureSetup;
	}

	public static GpuTexture texture() {
		return texture;
	}
}
