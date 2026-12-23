package ru.nursultan.port.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.extra.EzraState;
import ru.nursultan.port.extra.PlayerModelTweaks;

/** BigPlayer / SmallPlayer / CustomPlayerModel: запоминает настройки в состоянии и масштабирует модель. */
@Mixin(LivingEntityRenderer.class)
public abstract class PlayerScaleMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void ezradlc$extract(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        try {
            EzraState data = (EzraState) state;
            data.ezradlc$scale(PlayerModelTweaks.scaleFor(entity));
            data.ezradlc$mode(PlayerModelTweaks.modeFor(entity));
        } catch (Throwable ignored) {
            // rendering must continue
        }
    }

    @Inject(method = "scale", at = @At("TAIL"), require = 0)
    private void ezradlc$scale(LivingEntityRenderState state, PoseStack poseStack, CallbackInfo ci) {
        try {
            float s = ((EzraState) state).ezradlc$scale();
            if (s != 1.0f) {
                poseStack.scale(s, s, s);
            }
        } catch (Throwable ignored) {
            // rendering must continue
        }
    }
}
