package ru.nursultan.port.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.nursultan.port.NursultanClient;

@Mixin(KeyboardHandler.class)
abstract class KeyboardMixin {
    @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void nursultan$press(long window,int action,KeyEvent key,CallbackInfo ci) {
        if (window == Minecraft.getInstance().getWindow().handle() && NursultanClient.input(key.key(),action)) ci.cancel();
    }
}

@Mixin(MouseHandler.class)
abstract class MouseMixin {
    @Inject(method="onButton",at=@At("HEAD"),cancellable=true)
    private void nursultan$press(long window,MouseButtonInfo button,int action,CallbackInfo ci) {
        if (window == Minecraft.getInstance().getWindow().handle() && NursultanClient.input(button.button(),action)) ci.cancel();
    }
}

@Mixin(Minecraft.class)
abstract class ItemUseMixin {
    @ModifyConstant(method="startUseItem",constant=@Constant(intValue=4))
    private int nursultan$delay(int vanilla) { return NursultanClient.useDelay(vanilla); }
}

@Mixin(LivingEntity.class)
abstract class JumpMixin {
    @Shadow private int noJumpDelay;
    @Inject(method="aiStep",at=@At("HEAD"))
    private void nursultan$jump(CallbackInfo ci) {
        if ((Object)this instanceof LocalPlayer && (NursultanClient.noJumpDelay() || ru.nursultan.port.movement.MovementModules.shouldZeroJumpDelay())) noJumpDelay=0;
    }
}

@Mixin(LightTexture.class)
abstract class VisionMixin {
    // The fourth lightmap uniform carries the night-vision/conduit factor modified by the 1.16.5 event.
    @ModifyArg(method="updateLightTexture",at=@At(value="INVOKE",
            target="Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",ordinal=3),index=0)
    private float nursultan$vision(float vanilla) { return NursultanClient.vision(vanilla); }
}

@Mixin(net.minecraft.client.renderer.GameRenderer.class)
abstract class AspectMixin {
    @ModifyArg(method="getProjectionMatrix",at=@At(value="INVOKE",
            target="Lorg/joml/Matrix4f;perspective(FFFF)Lorg/joml/Matrix4f;",remap=false),index=1)
    private float nursultan$aspect(float vanilla) { return NursultanClient.aspect(vanilla); }
}
