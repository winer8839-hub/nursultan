package ru.nursultan.port.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.extra.PlayerModelTweaks;

/** BigPlayer / SmallPlayer: масштабирует модель игрока при отрисовке. */
@Mixin(LivingEntityRenderer.class)
public abstract class PlayerScaleMixin {
    @Inject(method = "scale", at = @At("TAIL"), require = 0)
    private void ezradlc$scale(LivingEntityRenderState state, PoseStack poseStack, CallbackInfo ci) {
        try {
            float s = PlayerModelTweaks.scaleFor(state.id);
            if (s != 1.0f) {
                poseStack.scale(s, s, s);
            }
        } catch (Throwable ignored) {
            // rendering must continue
        }
    }
}
