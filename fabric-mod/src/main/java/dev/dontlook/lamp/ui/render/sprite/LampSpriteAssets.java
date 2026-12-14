package dev.dontlook.lamp.ui.render.sprite;

import dev.dontlook.lamp.LampClient;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.render.assets.SpriteAssetPack;
import dev.dontlook.lamp.ui.core.render.assets.SpriteAssetRegistry;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

/** Fabric reload bridge for sprite packs and missing-PNG diagnostics. */
public final class LampSpriteAssets {
	private static final SpriteAssetRegistry REGISTRY = new SpriteAssetRegistry();
	private static boolean initialized;

	private LampSpriteAssets() {
	}

	public static void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES)
			.registerReloadListener(new ReloadListener());
	}

	public static SpriteAssetRegistry registry() {
		return REGISTRY;
	}

	public static void register(SpriteAssetPack pack) {
		REGISTRY.register(pack);
	}

	private static final class ReloadListener implements SimpleSynchronousResourceReloadListener {
		@Override
		public Identifier getFabricId() {
			return Identifier.fromNamespaceAndPath(LampClient.MOD_ID, "sprite_assets");
		}

		@Override
		public void onResourceManagerReload(ResourceManager manager) {
			REGISTRY.beginValidation();
			for (SpriteSkin skin : REGISTRY.skins()) {
				Identifier texture = Identifier.tryParse(skin.texture());
				if (texture == null) {
					REGISTRY.reportMissingTexture(skin, "invalid resource identifier");
					continue;
				}
				if (manager.getResource(texture).isEmpty()) {
					REGISTRY.reportMissingTexture(
						skin,
						"expected PNG at assets/" + texture.getNamespace() + "/" + texture.getPath()
					);
				}
			}
			for (String diagnostic : REGISTRY.diagnostics()) {
				LampClient.LOGGER.warn("Lamp sprite asset: {}", diagnostic);
			}
		}
	}
}
