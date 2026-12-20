package ru.nursultan.port.mixin.visual;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nursultan.port.visual.RemovalsFeature;

@Mixin(Camera.class)
public abstract class RemovalsCameraClipMixin {
    @Inject(method = "getMaxZoom(F)F", at = @At("HEAD"), cancellable = true)
    private void nursultan$noCameraClip(float desiredCameraDistance, CallbackInfoReturnable<Float> cir) {
        if (RemovalsFeature.cameraClip()) {
            cir.setReturnValue(desiredCameraDistance);
        }
    }
}
