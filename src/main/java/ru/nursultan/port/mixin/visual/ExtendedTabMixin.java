package ru.nursultan.port.mixin.visual;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.visual.AnimationsFeature;
import ru.nursultan.port.visual.ExtendedTabFeature;

@Mixin(PlayerTabOverlay.class)
public abstract class ExtendedTabMixin {
    @ModifyConstant(method = "getPlayerInfos", constant = @Constant(longValue = 80L))
    private long nursultan$extendTabLimit(long original) {
        return ExtendedTabFeature.enabled() ? ExtendedTabFeature.maxTotalPlayers() : original;
    }

    @ModifyConstant(method = "render", constant = @Constant(intValue = 20))
    private int nursultan$extendRowsPerCol(int original) {
        return ExtendedTabFeature.enabled() ? ExtendedTabFeature.playersPerColumn() : original;
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void nursultan$beginTabAnim(GuiGraphics g, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        AnimationsFeature.beginTabAnimation(g, width);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void nursultan$endTabAnim(GuiGraphics g, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        AnimationsFeature.endTabAnimation(g);
    }
}
