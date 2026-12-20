package ru.nursultan.port.player.mixin;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.DisconnectionDetails;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.player.FuntimeAnnouncements;
@Mixin(ClientCommonPacketListenerImpl.class)
abstract class HelperDisconnectMixin {
    @Inject(method="onDisconnect",at=@At("HEAD"))
    private void nursultan$banNotice(DisconnectionDetails details,CallbackInfo ci){FuntimeAnnouncements.disconnected(details.reason());}
}
