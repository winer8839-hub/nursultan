package ru.nursultan.port.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nursultan.port.fake.FakeCars;

/** Прячет настоящую лодку или гаста, пока вместо них рисуется машина или вертолёт. */
@Mixin(EntityRenderer.class)
public abstract class HideReplacedMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void ezradlc$hide(Entity entity, Frustum frustum, double camX, double camY, double camZ,
                              CallbackInfoReturnable<Boolean> cir) {
        try {
            if (FakeCars.shouldHide(entity)) {
                cir.setReturnValue(false);
            }
        } catch (Throwable ignored) {
            // keep the original model
        }
    }
}
