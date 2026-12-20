package ru.nursultan.port.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.nursultan.port.ui.NursultanMainMenuScreen;

@Mixin(Minecraft.class)
public abstract class MainMenuMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen nursultan$replaceTitleScreen(Screen screen) {
        if (screen instanceof TitleScreen
            && System.getProperty("nursultan.verification.focus", "").isEmpty()
            && !Boolean.getBoolean("nursultan.vanillaTitle")) {
            return new NursultanMainMenuScreen();
        }
        return screen;
    }
}
