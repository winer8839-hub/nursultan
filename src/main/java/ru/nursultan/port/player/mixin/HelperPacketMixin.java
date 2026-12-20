package ru.nursultan.port.player.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.player.FuntimeEvents;
import ru.nursultan.port.player.FuntimeTraps;
import ru.nursultan.port.player.PlayerNetworkHelpers;

@Mixin(ClientPacketListener.class)
abstract class HelperPacketMixin {
    @Inject(method="handleTakeItemEntity",at=@At("HEAD"))
    private void nursultan$pickup(ClientboundTakeItemEntityPacket packet,CallbackInfo ci){FuntimeEvents.take(packet);}
    @Inject(method="handleContainerSetSlot",at=@At("HEAD"))
    private void nursultan$container(ClientboundContainerSetSlotPacket packet,CallbackInfo ci){FuntimeEvents.slot(packet);}
    @Inject(method="handleChunkBlocksUpdate",at=@At("TAIL"))
    private void nursultan$blocks(ClientboundSectionBlocksUpdatePacket packet,CallbackInfo ci){FuntimeTraps.changed(packet);}
    @Inject(method="handleRespawn",at=@At("HEAD"))
    private void nursultan$respawnReset(ClientboundRespawnPacket packet,CallbackInfo ci){PlayerNetworkHelpers.onRespawnPacket();}
}
