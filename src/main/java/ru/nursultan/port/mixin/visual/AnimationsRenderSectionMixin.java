package ru.nursultan.port.mixin.visual;

import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.visual.AnimationsFeature;

@Mixin(SectionRenderDispatcher.RenderSection.class)
public abstract class AnimationsRenderSectionMixin {
    @Inject(method = "reset()V", at = @At("HEAD"))
    private void nursultan$onResetSection(CallbackInfo ci) {
        AnimationsFeature.resetChunkSection((SectionRenderDispatcher.RenderSection) (Object) this);
    }

    @Inject(method = "setSectionMesh", at = @At("TAIL"))
    private void nursultan$onSetMesh(SectionMesh mesh, CallbackInfo ci) {
        AnimationsFeature.markSectionCompiled((SectionRenderDispatcher.RenderSection) (Object) this);
    }
}
