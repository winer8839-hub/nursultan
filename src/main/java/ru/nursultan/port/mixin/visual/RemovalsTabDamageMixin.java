package ru.nursultan.port.mixin.visual;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.nursultan.port.visual.RemovalsFeature;

@Mixin(PlayerTabOverlay.class)
public abstract class RemovalsTabDamageMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private Objective nursultan$hideTabDamage(Objective objective) {
        return RemovalsFeature.tabDamage() ? null : objective;
    }
}
