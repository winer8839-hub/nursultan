package ru.nursultan.port.mixin.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.visual.BlockScanFeature;
import ru.nursultan.port.visual.ParticlesFeature;

@Mixin(ClientPacketListener.class)
public abstract class VisualPacketMixin {
    @Inject(method = "handleExplosion", at = @At("TAIL"))
    private void nursultan$onExplosion(ClientboundExplodePacket packet, CallbackInfo ci) {
        var c = packet.center();
        BlockScanFeature.onExplosion(c.x, c.y, c.z);
    }

    @Inject(method = "handleChunkBlocksUpdate", at = @At("TAIL"))
    private void nursultan$onChunkBlocksUpdate(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread()) {
            packet.runUpdates((pos, state) -> BlockScanFeature.onSectionBlockUpdate(pos, state));
        }
    }

    @Inject(method = "handleBlockUpdate", at = @At("TAIL"))
    private void nursultan$onBlockUpdate(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread()) {
            BlockScanFeature.onSingleBlockUpdate(packet.getPos(), packet.getBlockState());
        }
    }

    @Inject(method = "handleAnimate", at = @At("TAIL"))
    private void nursultan$onAnimate(ClientboundAnimatePacket packet, CallbackInfo ci) {
        if (packet.getAction() == ClientboundAnimatePacket.CRITICAL_HIT && ParticlesFeature.enabled()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity target = mc.level.getEntity(packet.getId());
                ParticlesFeature.spawnCritBurst(target);
            }
        }
    }

    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void nursultan$onEntityEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        if (packet.getEventId() == 35 && ParticlesFeature.enabled()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity e = packet.getEntity(mc.level);
                if (e != null) {
                    ParticlesFeature.onTotemPop(e.getX(), e.getY(), e.getZ());
                }
            }
        }
    }
}
