package ru.nursultan.port.combat.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.combat.AttackAura;

@Mixin(LocalPlayer.class)
abstract class AuraPlayerMixin {
    @Inject(method="tick",at=@At("HEAD"))
    private void nursultan$tick(CallbackInfo ci) {AttackAura.tick((LocalPlayer)(Object)this);}
    @Inject(method="sendPosition",at=@At("HEAD"))
    private void nursultan$aim(CallbackInfo ci) {AttackAura.beforePosition();}
    @Inject(method="sendPosition",at=@At("RETURN"))
    private void nursultan$attack(CallbackInfo ci) {AttackAura.afterPosition();}
    @Inject(method="tick",at=@At("TAIL"))
    private void nursultan$finishVehicle(CallbackInfo ci) {AttackAura.afterPosition();}
    @Inject(method="aiStep",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/ClientInput;tick()V",shift=At.Shift.AFTER))
    private void nursultan$input(CallbackInfo ci) {AttackAura.correctInput((LocalPlayer)(Object)this);}
    @Inject(method="applyInput",at=@At("HEAD"))
    private void nursultan$cameraInput(CallbackInfo ci) {AttackAura.beforeCameraInput((LocalPlayer)(Object)this);}
    @Inject(method="applyInput",at=@At("RETURN"))
    private void nursultan$restoreInputAim(CallbackInfo ci) {AttackAura.afterCameraInput((LocalPlayer)(Object)this);}
}

@Mixin(MultiPlayerGameMode.class)
abstract class AuraAttackMixin {
    @Inject(method="attack",at=@At("HEAD"))
    private void nursultan$timer(CallbackInfo ci) {AttackAura.attacked();}
}

@Mixin(net.minecraft.world.entity.Entity.class)
abstract class AuraSprintMixin {
    @Inject(method="setSprinting",at=@At("HEAD"),cancellable=true)
    private void nursultan$sprintReset(boolean sprinting,CallbackInfo ci) {
        if(sprinting && AttackAura.sprintBlocked((net.minecraft.world.entity.Entity)(Object)this))ci.cancel();
    }
}

@Mixin(net.minecraft.client.renderer.entity.LivingEntityRenderer.class)
abstract class AuraRenderMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",at=@At("TAIL"))
    private void nursultan$pose(net.minecraft.world.entity.LivingEntity entity,
            net.minecraft.client.renderer.entity.state.LivingEntityRenderState state,float partialTick,CallbackInfo ci) {
        AttackAura.renderRotation(entity,state,partialTick);
    }
}
