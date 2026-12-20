package ru.nursultan.port.mixin.visual;

import net.minecraft.client.renderer.entity.layers.ArrowLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nursultan.port.visual.RemovalsFeature;

@Mixin(ArrowLayer.class)
public abstract class RemovalsArrowLayerMixin {
    @Inject(method = "numStuck(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)I", at = @At("HEAD"), cancellable = true)
    private void nursultan$hideStuckArrows(AvatarRenderState state, CallbackInfoReturnable<Integer> cir) {
        if (RemovalsFeature.arrowsInPlayer()) {
            cir.setReturnValue(0);
        }
    }
}
