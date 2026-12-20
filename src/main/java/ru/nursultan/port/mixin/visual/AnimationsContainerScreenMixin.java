package ru.nursultan.port.mixin.visual;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.visual.AnimationsFeature;

@Mixin(AbstractContainerScreen.class)
public abstract class AnimationsContainerScreenMixin extends Screen {
    protected AnimationsContainerScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init()V", at = @At("HEAD"))
    private void nursultan$markContainerInit(CallbackInfo ci) {
        AnimationsFeature.markContainerOpened();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void nursultan$beginContainerAnim(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AnimationsFeature.beginInventoryAnimation(guiGraphics, this.width, this.height);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void nursultan$endContainerAnim(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AnimationsFeature.endInventoryAnimation(guiGraphics);
    }
}
