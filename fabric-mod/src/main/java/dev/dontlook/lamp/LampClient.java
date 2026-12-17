package dev.dontlook.lamp;

import dev.dontlook.lamp.ui.render.WindowSurfaceRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import dev.dontlook.lamp.ui.core.config.ConfigStore;
import dev.dontlook.lamp.ui.core.config.UiConfig;
import dev.dontlook.lamp.ui.core.icon.LampIcons;
import dev.dontlook.lamp.ui.hud.PinnedHudState;
import dev.dontlook.lamp.ui.render.LampPipelines;
import dev.dontlook.lamp.ui.render.sprite.LampSpriteAssets;
import dev.dontlook.lamp.ui.screen.ClickGuiScreen;
import dev.dontlook.lamp.ui.spike.SpikeScreen;
import dev.dontlook.lamp.world.demo.WorldDemoScreen;
import dev.dontlook.lamp.world.LampWorldRenderer;
import dev.dontlook.lamp.world.EntityGlowPostProcessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;

public final class LampClient implements ClientModInitializer {
	public static final String MOD_ID = "lamp";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyMapping openGui;
	private static ConfigStore configStore;
	private static Path configPath;
	private static UiConfig startupConfig;
	private static final boolean CLICKGUI_SPIKE =
		"clickgui".equalsIgnoreCase(System.getenv("LAMP_SPIKE"));
	private static final boolean WORLD_DEMO_SPIKE =
		"world".equalsIgnoreCase(System.getenv("LAMP_SPIKE"));

	private static int spikeTicks = -1;
	private static boolean screenshotRequested;

	@Override
	public void onInitializeClient() {
		LampPipelines.init();
		PictureInPictureRendererRegistry.register(context -> new WindowSurfaceRenderer());
		LampSpriteAssets.initialize();
		LampIcons.defaults().exportTo(LampSpriteAssets.registry());
		LampWorldRenderer.initialize();
		EntityGlowPostProcessor.initialize();
		HudElementRegistry.addLast(
			Identifier.fromNamespaceAndPath(MOD_ID, "pinned_windows"),
			new PinnedHudState.Element()
		);
		configStore = new ConfigStore(message -> LOGGER.warn(message));
		configPath = Minecraft.getInstance().gameDirectory.toPath()
			.resolve("config")
			.resolve("lamp")
			.resolve("ui.json");
		startupConfig = configStore.load(configPath);

		KeyMapping.Category category = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(MOD_ID, "main")
		);
		InputConstants.Key toggleKey = InputConstants.getKey("key.keyboard.right.shift");
		openGui = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.lamp.open_gui", toggleKey.getType(), toggleKey.getValue(), category),
			KeyMappingContext.IN_GAME
		);

		ClientTickEvents.END_CLIENT_TICK.register(LampClient::onEndTick);
	}

	private static void onEndTick(Minecraft minecraft) {
		while (openGui.consumeClick()) {
			startupConfig = configStore.load(configPath);
			minecraft.gui.setScreen(new ClickGuiScreen(startupConfig, configPath, configStore));
		}

		if (System.getenv("LAMP_SPIKE") == null) {
			return;
		}

		if (spikeTicks < 0) {
			if (minecraft.gui.overlay() == null && minecraft.gui.screen() instanceof TitleScreen) {
				LampPipelines.init();
				minecraft.gui.setScreen(WORLD_DEMO_SPIKE
					? new WorldDemoScreen()
					: CLICKGUI_SPIKE
						? new ClickGuiScreen(UiConfig.defaults(), configPath, configStore)
						: new SpikeScreen());
				spikeTicks = 0;
				LOGGER.info("LAMP_SPIKE opened {} screen",
					WORLD_DEMO_SPIKE ? "world demo"
						: CLICKGUI_SPIKE ? "ClickGUI" : "render spike");
			}
			return;
		}

		spikeTicks++;

		if (spikeTicks == 30) {
			File dir = minecraft.gameDirectory;
			LOGGER.info("LAMP_SPIKE writing screenshot to {}", dir.getAbsolutePath());
			String fileName = WORLD_DEMO_SPIKE
				? "lamp-world-demo.png"
				: CLICKGUI_SPIKE ? "lamp-clickgui.png" : "lamp-spike.png";
			Screenshot.grab(dir, fileName, minecraft.gameRenderer.mainRenderTarget(), 1,
				message -> LOGGER.info("LAMP_SPIKE screenshot: {}", message.getString()));
			screenshotRequested = true;
		}

		if (screenshotRequested && spikeTicks == 80) {
			LOGGER.info("LAMP_SPIKE finished, stopping client");
			minecraft.stop();
		}
	}
}
