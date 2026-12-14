package dev.dontlook.lamp.mixin;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes the package-private factory needed for Lamp's custom world pipelines. */
@Mixin(RenderType.class)
public interface RenderTypeAccess {
	@Invoker("create")
	static RenderType lamp$create(String name, RenderSetup setup) {
		throw new AssertionError();
	}
}
