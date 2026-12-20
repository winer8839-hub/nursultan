package ru.nursultan.port.combat.mixin;

import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.combat.AuraCriticalBuffer;
import ru.nursultan.port.combat.CombatModules;

@Mixin(Connection.class)
abstract class AuraPacketMixin {
    @Inject(method="send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",at=@At("HEAD"),cancellable=true)
    private void nursultan$criticalQueue(Packet<?> packet,ChannelFutureListener listener,boolean flush,CallbackInfo ci) {
        Connection self = (Connection)(Object)this;
        if(AuraCriticalBuffer.intercept(self,packet,listener,flush) || CombatModules.interceptOutbound(self,packet,listener,flush))ci.cancel();
    }
}
