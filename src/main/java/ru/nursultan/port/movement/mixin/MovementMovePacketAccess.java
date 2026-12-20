package ru.nursultan.port.movement.mixin;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerboundMovePlayerPacket.class)
public interface MovementMovePacketAccess {
    @Accessor("onGround")
    boolean nursultan$onGround();

    @Mutable
    @Accessor("onGround")
    void nursultan$onGround(boolean value);

    @Mutable
    @Accessor("x")
    void nursultan$x(double value);

    @Mutable
    @Accessor("z")
    void nursultan$z(double value);
}
