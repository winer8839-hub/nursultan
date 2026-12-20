package ru.nursultan.port.mixin.misc;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nursultan.port.misc.MiscHelpers;

@Mixin(PlayerTabOverlay.class)
public abstract class MiscPlayerTabOverlayMixin {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void nursultan$protectTabName(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        Component current = cir.getReturnValue();
        Component updated = MiscHelpers.protectTabName(info, current);
        if (updated != current) {
            cir.setReturnValue(updated);
        }
    }
}
