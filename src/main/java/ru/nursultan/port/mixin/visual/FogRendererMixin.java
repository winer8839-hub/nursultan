package ru.nursultan.port.mixin.visual;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nursultan.port.visual.AmbienceFeature;

import java.nio.ByteBuffer;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Unique
    private Vector4f nursultan$overrideFogColor;
    @Unique
    private float nursultan$lastRenderBlocks = 128.0f;

    @Shadow
    private void updateBuffer(ByteBuffer buf, int offset, Vector4f color, float envStart, float envEnd,
                              float rdStart, float rdEnd, float skyEnd, float cloudEnd) {
    }

    @Inject(method = "setupFog", at = @At("HEAD"))
    private void nursultan$captureRenderDist(Camera camera, int renderDistanceChunks, DeltaTracker delta,
                                             float darken, ClientLevel level, CallbackInfoReturnable<Vector4f> cir) {
        this.nursultan$lastRenderBlocks = Math.max(16.0f, renderDistanceChunks * 16.0f);
        this.nursultan$overrideFogColor = null;
    }

    @Redirect(
        method = "setupFog",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"
        )
    )
    private void nursultan$modifyFogBuffer(FogRenderer instance, ByteBuffer buf, int offset, Vector4f color,
                                           float envStart, float envEnd, float rdStart, float rdEnd,
                                           float skyEnd, float cloudEnd) {
        if (!AmbienceFeature.enabled() || "Ничего не делать".equals(AmbienceFeature.fogMode())) {
            this.updateBuffer(buf, offset, color, envStart, envEnd, rdStart, rdEnd, skyEnd, cloudEnd);
            return;
        }
        FogData data = new FogData();
        data.environmentalStart = envStart;
        data.environmentalEnd = envEnd;
        data.renderDistanceStart = rdStart;
        data.renderDistanceEnd = rdEnd;
        data.skyEnd = skyEnd;
        data.cloudEnd = cloudEnd;
        Vector4f adjustedColor = AmbienceFeature.applyFog(data, color, this.nursultan$lastRenderBlocks);
        if ("Переопределить".equals(AmbienceFeature.fogMode())) {
            this.nursultan$overrideFogColor = adjustedColor;
        }
        this.updateBuffer(buf, offset, adjustedColor, data.environmentalStart, data.environmentalEnd,
            data.renderDistanceStart, data.renderDistanceEnd, data.skyEnd, data.cloudEnd);
    }

    @Inject(method = "setupFog", at = @At("RETURN"), cancellable = true)
    private void nursultan$overrideReturnFogColor(Camera camera, int renderDistanceChunks, DeltaTracker delta,
                                                  float darken, ClientLevel level, CallbackInfoReturnable<Vector4f> cir) {
        if (this.nursultan$overrideFogColor != null) {
            cir.setReturnValue(this.nursultan$overrideFogColor);
            this.nursultan$overrideFogColor = null;
        }
    }
}
