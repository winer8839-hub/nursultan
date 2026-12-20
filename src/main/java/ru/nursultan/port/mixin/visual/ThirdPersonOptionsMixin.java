package ru.nursultan.port.mixin.visual;

import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.visual.ThirdPersonFeature;

@Mixin(Options.class)
public abstract class ThirdPersonOptionsMixin {
    @Inject(method = "setCameraType(Lnet/minecraft/client/CameraType;)V", at = @At("HEAD"))
    private void nursultan$onPerspectiveToggle(CameraType type, CallbackInfo ci) {
        ThirdPersonFeature.onPerspectiveToggleKey();
    }
}
