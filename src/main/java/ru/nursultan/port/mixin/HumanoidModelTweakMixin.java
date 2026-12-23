package ru.nursultan.port.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.extra.EzraState;
import ru.nursultan.port.extra.PlayerModelTweaks;

/** CustomPlayerModel: меняет пропорции частей тела после расчёта анимации. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelTweakMixin {
    @Inject(method = "setupAnim", at = @At("TAIL"), require = 0)
    private void ezradlc$tweak(HumanoidRenderState state, CallbackInfo ci) {
        try {
            int mode = ((EzraState) state).ezradlc$mode();
            PlayerModelTweaks.applyModel((HumanoidModel<?>) (Object) this, mode, true);
        } catch (Throwable ignored) {
            // rendering must continue
        }
    }
}
