package ru.nursultan.port.movement.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface MovementCameraAccess {
    @Invoker("setPosition")
    void nursultan$setPosition(double x, double y, double z);

    @Invoker("setRotation")
    void nursultan$setRotation(float yaw, float pitch);
}
