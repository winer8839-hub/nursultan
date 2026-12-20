package ru.nursultan.port.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.ui.UiBlur;

@Mixin(GameRenderer.class)
abstract class UiBlurMixin {
    @Inject(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/render/state/GuiRenderState;reset()V"))
    private void nursultan$prepareBlur(CallbackInfo ci) {UiBlur.prepare();}
    @Inject(method="close",at=@At("HEAD"))
    private void nursultan$closeBlur(CallbackInfo ci) {UiBlur.close();}
}
