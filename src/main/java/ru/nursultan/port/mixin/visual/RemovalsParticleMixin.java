package ru.nursultan.port.mixin.visual;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.visual.RemovalsFeature;

@Mixin(ParticleEngine.class)
public abstract class RemovalsParticleMixin {
    @Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void nursultan$skipParticle(Particle particle, CallbackInfo ci) {
        if (RemovalsFeature.shouldSkipParticle(particle)) {
            ci.cancel();
        }
    }
}
