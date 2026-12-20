package ru.nursultan.port.mixin.visual;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.visual.AmbienceFeature;

@Mixin(ClientLevel.class)
public abstract class AmbienceLevelMixin {
    @Inject(method = "tickTime", at = @At("TAIL"))
    private void nursultan$overrideTickTime(CallbackInfo ci) {
        long target = AmbienceFeature.timeOverride();
        if (target >= 0L) {
            ((ClientLevel) (Object) this).getLevelData().setDayTime(target);
        }
    }

    @Inject(method = "setTimeFromServer", at = @At("TAIL"))
    private void nursultan$ignoreServerTime(long gameTime, long dayTime, boolean tickDayTime, CallbackInfo ci) {
        long target = AmbienceFeature.timeOverride();
        if (target >= 0L) {
            ((ClientLevel) (Object) this).getLevelData().setDayTime(target);
        }
    }
}
