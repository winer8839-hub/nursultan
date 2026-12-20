package ru.nursultan.port.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.ui.LoadingArt;

/** Paints the EzraDLC loading screen over the vanilla overlay. Failures are silent. */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void ezradlc$render(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        try {
            LoadingArt.render(graphics);
        } catch (Throwable ignored) {
            // keep vanilla loading screen visible
        }
    }
}
