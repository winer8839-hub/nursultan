package ru.nursultan.port.mixin.misc;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MiscMinecraftAccess {
    @Invoker("startAttack")
    boolean nursultan$startAttack();

    @Invoker("startUseItem")
    void nursultan$startUseItem();
}
