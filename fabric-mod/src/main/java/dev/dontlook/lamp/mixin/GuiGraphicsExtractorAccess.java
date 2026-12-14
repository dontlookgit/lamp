package dev.dontlook.lamp.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * There is no public API to append a custom {@code GuiElementRenderState}.
 * The extractor owns a private {@link GuiRenderState}; expose it so Lamp can
 * submit its own element states through the exact same path vanilla uses.
 */
@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsExtractorAccess {
	@Accessor("guiRenderState")
	GuiRenderState lamp$getGuiRenderState();
}
