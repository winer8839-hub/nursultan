package ru.nursultan.port.mixin.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nursultan.port.visual.EntityEspFeature;

@Mixin(Minecraft.class)
public abstract class EntityEspMinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void nursultan$enableEspGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (EntityEspFeature.shouldGlow(entity)) {
            cir.setReturnValue(true);
        }
    }
}
