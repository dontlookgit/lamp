package dev.dontlook.lamp.headless;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.DeviceInfo;
import com.mojang.renderpearl.api.device.GpuDebugOptions;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import org.joml.Vector4f;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLInit;
import org.lwjgl.sdl.SDLMain;
import org.lwjgl.util.shaderc.Shaderc;

import java.nio.ByteBuffer;
import java.util.Optional;

/** Windowless Vulkan device + shaderc + offscreen copy-back smoke harness. */
public final class HeadlessGpuHarness {
	private static final String VERTEX_SHADER = """
		#version 450
		void main() {
			gl_Position = vec4(0.0, 0.0, 0.0, 1.0);
		}
		""";

	private HeadlessGpuHarness() {
	}

	public static Report run() {
		VulkanBackend backend = new VulkanBackend();
		SDLMain.SDL_SetMainReady();
		boolean initializeVideo = SDLInit.SDL_WasInit(SDLInit.SDL_INIT_VIDEO) == 0;
		if (initializeVideo) {
			SDLHints.SDL_SetHint(SDLHints.SDL_HINT_VIDEO_DRIVER, "offscreen");
			if (!SDLInit.SDL_Init(SDLInit.SDL_INIT_VIDEO)) {
				throw new IllegalStateException("SDL video initialization failed");
			}
		}
		try {
			backend.loadLibrary();
			byte[] spirv = compileVertexShader();
			GpuDevice device = backend.createDevice(
				"Lamp Headless",
				1,
				new GpuDebugOptions(1, true, true, false, false, false)
			);
			try {
				int[] pixel = clearAndReadPixel(device);
				DeviceInfo info = device.getDeviceInfo();
				return new Report(info.backendName(), info.name(), spirv.length, pixel[0], pixel[1], pixel[2], pixel[3]);
			} finally {
				device.close();
			}
		} catch (Exception exception) {
			throw new IllegalStateException("Windowless Vulkan harness failed", exception);
		} finally {
			backend.unloadLibrary();
			if (initializeVideo) {
				SDLInit.SDL_QuitSubSystem(SDLInit.SDL_INIT_VIDEO);
			}
		}
	}

	public record Report(
		String backend,
		String device,
		int spirvBytes,
		int red,
		int green,
		int blue,
		int alpha
	) {
		public boolean passes() {
			return spirvBytes > 4 && red == 18 && green == 52 && blue == 86 && alpha == 255;
		}
	}

	public static void main(String[] args) {
		Report report = run();
		System.out.printf(
			"Headless %s (%s): SPIR-V=%d bytes, pixel=(%d,%d,%d,%d)%n",
			report.backend(), report.device(), report.spirvBytes(),
			report.red(), report.green(), report.blue(), report.alpha()
		);
		if (!report.passes()) {
			throw new AssertionError("Headless offscreen pixel did not match");
		}
	}

	private static byte[] compileVertexShader() {
		long compiler = Shaderc.shaderc_compiler_initialize();
		long options = Shaderc.shaderc_compile_options_initialize();
		long result = 0L;
		try {
			result = Shaderc.shaderc_compile_into_spv(
				compiler, VERTEX_SHADER, Shaderc.shaderc_vertex_shader,
				"lamp_headless.vert", "main", options
			);
			int status = Shaderc.shaderc_result_get_compilation_status(result);
			if (status != Shaderc.shaderc_compilation_status_success) {
				throw new IllegalStateException("Shaderc failed: "
					+ Shaderc.shaderc_result_get_error_message(result));
			}
			ByteBuffer data = Shaderc.shaderc_result_get_bytes(result);
			byte[] copy = new byte[data.remaining()];
			data.get(copy);
			return copy;
		} finally {
			if (result != 0L) {
				Shaderc.shaderc_result_release(result);
			}
			Shaderc.shaderc_compile_options_release(options);
			Shaderc.shaderc_compiler_release(compiler);
		}
	}

	private static int[] clearAndReadPixel(GpuDevice device) {
		GpuTexture texture = device.createTexture(
			"lamp-headless-color",
			GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_SRC,
			GpuFormat.RGBA8_UNORM,
			4, 4, 1, 1
		);
		GpuTextureView view = device.createTextureView(texture);
		GpuBuffer buffer = device.createBuffer(
			() -> "lamp-headless-readback",
			GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ,
			64
		);
		CommandEncoder encoder = device.createCommandEncoder();
		GpuFence fence = encoder.createFence();
		try {
			RenderPassLayout layout = RenderPassLayout.simple(
				"lamp_headless_clear", GpuFormat.RGBA8_UNORM, 1
			);
			try (RenderPass pass = encoder.createRenderPass(
				() -> "lamp headless clear",
				layout,
				view,
				Optional.of(new Vector4f(18.0f / 255.0f, 52.0f / 255.0f, 86.0f / 255.0f, 1.0f))
			)) {
				// Clear is attached to render-pass creation.
			}
			encoder.copyTextureToBuffer(texture, buffer, 0L, 0);
			encoder.submit();
			if (!fence.awaitCompletion(5_000_000_000L)) {
				throw new IllegalStateException("Timed out waiting for headless GPU copy");
			}
			try (var mapped = buffer.slice().map(true, false)) {
				ByteBuffer data = mapped.data();
				return new int[]{data.get(0) & 0xFF, data.get(1) & 0xFF, data.get(2) & 0xFF, data.get(3) & 0xFF};
			}
		} finally {
			fence.close();
			buffer.close();
			view.close();
			texture.close();
		}
	}
}
