package ru.nursultan.port.mixin.visual;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nursultan.port.visual.SeeInvisiblesFeature;

@Mixin(Entity.class)
public abstract class SeeInvisiblesEntityMixin {
    @Inject(method = "isInvisibleTo(Lnet/minecraft/world/entity/player/Player;)Z", at = @At("HEAD"), cancellable = true)
    private void nursultan$revealInvisibleEntity(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (SeeInvisiblesFeature.shouldReveal((Entity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
