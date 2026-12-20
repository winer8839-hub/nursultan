package ru.nursultan.port.mixin.visual;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nursultan.port.misc.MiscHelpers;
import ru.nursultan.port.visual.RemovalsFeature;
import ru.nursultan.port.visual.TagsFeature;

@Mixin(EntityRenderer.class)
public abstract class RemovalsEntityRendererMixin<T extends Entity, S extends EntityRenderState> {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void nursultan$hideRemovedEntities(T entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (RemovalsFeature.shouldHideEntity(entity) || (entity instanceof ItemFrame && MiscHelpers.hideItemFrames())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "shouldShowName", at = @At("HEAD"), cancellable = true)
    private void nursultan$hideHologramName(T entity, double distSq, CallbackInfoReturnable<Boolean> cir) {
        if ((RemovalsFeature.holograms() && entity instanceof ArmorStand) || TagsFeature.hidesVanillaNameTag(entity)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getShadowRadius", at = @At("HEAD"), cancellable = true)
    private void nursultan$removeEntityShadows(S state, CallbackInfoReturnable<Float> cir) {
        if (RemovalsFeature.shadows()) {
            cir.setReturnValue(0.0f);
        }
    }
}
