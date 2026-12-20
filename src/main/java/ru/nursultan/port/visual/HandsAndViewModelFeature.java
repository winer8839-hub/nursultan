package ru.nursultan.port.visual;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import ru.nursultan.port.Modules;
import ru.nursultan.port.combat.AttackAura;
import ru.nursultan.port.ui.VisualUi;

import java.util.OptionalInt;

/**
 * Combines ViewModel, SwordAnimations (11 custom first-person swing styles + SwingSpeed), and Hands glass shader.
 */
public final class HandsAndViewModelFeature {
    private static Modules.Entry viewModelModule;
    private static Modules.Option rightHandX;
    private static Modules.Option rightHandY;
    private static Modules.Option rightHandZ;
    private static Modules.Option rightScale;
    private static Modules.Option leftHandX;
    private static Modules.Option leftHandY;
    private static Modules.Option leftHandZ;
    private static Modules.Option leftScale;

    private static Modules.Entry swordModule;
    private static Modules.Option swordType;
    private static Modules.Option tiltStrength;
    private static Modules.Option swingSpeed;
    private static Modules.Option spinning;
    private static Modules.Option onlyWithAttackAura;

    private static Modules.Entry handsModule;
    private static Modules.Option handsColor;
    private static Modules.Option textureMix;

    private static TextureTarget handsTarget;
    private static TextureTarget handsBgTarget;
    private static volatile RenderTarget overrideMainTarget;
    private static RenderPipeline handsGlassPipeline;

    private HandsAndViewModelFeature() {
    }

    public static void init() {
        viewModelModule = Modules.implement("ViewModel");
        rightHandX = viewModelModule.number("rightHandX", "Правая рука X", 0.0, -1.0, 1.0, 0.05);
        rightHandY = viewModelModule.number("rightHandY", "Правая рука Y", 0.0, -1.0, 1.0, 0.05);
        rightHandZ = viewModelModule.number("rightHandZ", "Правая рука Z", 0.0, -1.0, 1.0, 0.05);
        rightScale = viewModelModule.number("rightScale", "Размер правой", 1.0, 0.1, 2.0, 0.05);
        leftHandX = viewModelModule.number("leftHandX", "Левая рука X", 0.0, -1.0, 1.0, 0.05);
        leftHandY = viewModelModule.number("leftHandY", "Левая рука Y", 0.0, -1.0, 1.0, 0.05);
        leftHandZ = viewModelModule.number("leftHandZ", "Левая рука Z", 0.0, -1.0, 1.0, 0.05);
        leftScale = viewModelModule.number("leftScale", "Размер левой", 1.0, 0.1, 2.0, 0.05);
        viewModelModule.action("reset", "Сбросить", () -> {
            rightHandX.setFraction(0.5);
            rightHandY.setFraction(0.5);
            rightHandZ.setFraction(0.5);
            rightScale.setFraction((1.0 - 0.1) / (2.0 - 0.1));
            leftHandX.setFraction(0.5);
            leftHandY.setFraction(0.5);
            leftHandZ.setFraction(0.5);
            leftScale.setFraction((1.0 - 0.1) / (2.0 - 0.1));
        });

        swordModule = Modules.implement("SwordAnimations");
        swordType = swordModule.choice("type", "Тип", "Мод 1",
            "Никакой", "Мод 1", "Мод 2", "Мод 3", "Мод 4", "Мод 5", "Мод 6", "Мод 7", "Мод 8", "Мод 9", "Мод 10", "Мод 11");
        tiltStrength = swordModule.number("tiltStrength", "Сила наклона", 3.0, 1.0, 10.0, 1.0)
            .visibleWhen(() -> swordType.selected("Мод 1") || swordType.selected("Мод 2") || swordType.selected("Мод 3")
                || swordType.selected("Мод 4") || swordType.selected("Мод 5") || swordType.selected("Мод 6"));
        swingSpeed = swordModule.number("swingSpeed", "Скорость", 6.0, 3.0, 10.0, 1.0)
            .visibleWhen(() -> !swordType.selected("Никакой"));
        spinning = swordModule.bool("spinning", "Крутиться всегда", false)
            .visibleWhen(() -> swordType.selected("Мод 8"));
        onlyWithAttackAura = swordModule.bool("onlyWithAttackAura", "Только при активной Attack Aura", false)
            .visibleWhen(() -> !swordType.selected("Никакой"));

        handsModule = Modules.implement("Hands");
        handsColor = handsModule.color("color", "Цвет", -7694081);
        textureMix = handsModule.number("textureMix", "Смешивание", 0.5, 0.0, 0.5, 0.1);
    }

    public static boolean viewModelEnabled() {
        return viewModelModule != null && viewModelModule.enabled();
    }

    public static void applyViewModel(PoseStack poseStack, HumanoidArm arm) {
        if (!viewModelEnabled()) {
            return;
        }
        boolean right = arm == HumanoidArm.RIGHT;
        float x = (float) (right ? rightHandX.number() : leftHandX.number());
        float y = (float) (right ? rightHandY.number() : leftHandY.number());
        float z = (float) (right ? rightHandZ.number() : leftHandZ.number());
        float scale = (float) (right ? rightScale.number() : leftScale.number());
        poseStack.translate(x, y, z);
        if (Math.abs(scale - 1.0f) > 1e-4f) {
            poseStack.scale(scale, scale, scale);
        }
    }

    public static boolean swordAnimationsActive(HumanoidArm arm, InteractionHand hand, ItemStack stack) {
        if (swordModule == null || !swordModule.enabled() || swordType == null || swordType.selected("Никакой")) {
            return false;
        }
        if (hand != InteractionHand.MAIN_HAND || stack.isEmpty()) {
            return false;
        }
        if (onlyWithAttackAura != null && onlyWithAttackAura.enabled()) {
            Modules.Entry aura = Modules.get("AttackAura");
            if (aura == null || !aura.enabled() || AttackAura.target() == null) {
                return false;
            }
        }
        return true;
    }

    public static int customSwingDuration(int vanillaDuration) {
        if (swordModule == null || !swordModule.enabled() || swordType == null || swordType.selected("Никакой")) {
            return vanillaDuration;
        }
        double speed = swingSpeed != null ? swingSpeed.number() : 6.0;
        return (int) Math.max(2, Math.round(36.0 / Math.max(1.0, speed)));
    }

    public static void applySwordAnimation(PoseStack poseStack, HumanoidArm arm, float equipProgress, float swingProgress, float partialTick) {
        String mode = String.valueOf(swordType.value());
        int s = arm == HumanoidArm.RIGHT ? 1 : -1;
        // SwordAnimations.java passes sin(swing * PI) and tilt * 10.0f to all Se implementations
        float animPower = Mth.sin(swingProgress * (float) Math.PI);
        float tiltDeg = (tiltStrength != null ? (float) tiltStrength.number() : 3.0f) * 10.0f;
        float speed = swingSpeed != null ? (float) swingSpeed.number() : 6.0f;

        switch (mode) {
            case "Мод 1" -> {
                // Sd.java
                poseStack.translate(s * 0.1f, 0.0f, -0.2f);
                poseStack.translate(s * 0.5f, -0.4f, -0.82f);
                poseStack.mulPose(Axis.YP.rotationDegrees(s * 90.0f));
                poseStack.mulPose(Axis.ZP.rotationDegrees(s * -60.0f));
                poseStack.mulPose(axisSigned(s, s * (-80.0f - tiltDeg * animPower)));
            }
            case "Мод 2" -> {
                // SI.java
                poseStack.translate(s * 0.56f, -0.52f, -0.72f);
                float f = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
                poseStack.mulPose(Axis.YP.rotationDegrees(s * (45.0f + f * -20.0f)));
                float g = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
                poseStack.mulPose(Axis.ZP.rotationDegrees(s * g * -20.0f));
                poseStack.mulPose(Axis.XP.rotationDegrees(g * -tiltDeg));
                poseStack.mulPose(Axis.YP.rotationDegrees(s * -45.0f));
            }
            case "Мод 3" -> {
                // SS.java
                poseStack.translate(s * 0.1f, 0.0f, -0.2f);
                poseStack.translate(s * 0.5f, -0.4f, -0.82f);
                poseStack.mulPose(axisSigned(s, s * -120.0f));
                poseStack.mulPose(Axis.YP.rotationDegrees(s * (-animPower * tiltDeg + 30.0f)));
                poseStack.mulPose(Axis.ZP.rotationDegrees(s * 90.0f));
            }
            case "Мод 4" -> {
                // Sk.java
                poseStack.translate(s * 0.1f, 0.0f, -0.2f);
                poseStack.translate(s * 0.5f, -0.4f, -0.82f);
                poseStack.mulPose(axisSigned(s, s * -120.0f));
                poseStack.mulPose(Axis.YP.rotationDegrees(s * (-animPower * tiltDeg)));
                poseStack.mulPose(Axis.ZP.rotationDegrees(s * 90.0f));
            }
            case "Мод 5" -> {
                // Sc.java
                float eff = tiltDeg / 100.0f * 40.0f;
                poseStack.translate(s * 0.3f, 0.0f, -0.3f);
                poseStack.translate(s * 0.6f, -0.6f, -0.9f);
                poseStack.mulPose(Axis.YP.rotationDegrees(s * 45.0f));
                poseStack.mulPose(Axis.YP.rotationDegrees(s * animPower * -(eff * 0.5f)));
                poseStack.mulPose(Axis.ZP.rotationDegrees(s * animPower * -(eff * 0.5f)));
                poseStack.mulPose(axisSigned(s, s * animPower * -eff));
                poseStack.translate(s * -0.5f, 0.2f, 0.0f);
                poseStack.mulPose(Axis.YP.rotationDegrees(s * 30.0f));
                poseStack.mulPose(axisSigned(s, s * -80.0f));
                poseStack.mulPose(Axis.YP.rotationDegrees(s * 60.0f));
            }
            case "Мод 6" -> {
                // Sx.java
                float eff = tiltDeg / 100.0f * 40.0f;
                poseStack.translate(s * 0.3f, 0.0f, -0.3f);
                poseStack.translate(s * 0.6f, -0.6f, -0.9f);
                poseStack.mulPose(Axis.YP.rotationDegrees(s * 45.0f));
                poseStack.mulPose(Axis.YP.rotationDegrees(s * animPower * eff));
                poseStack.mulPose(axisSigned(s, s * animPower * -eff));
                poseStack.translate(s * -0.5f, 0.2f, 0.0f);
                poseStack.mulPose(Axis.YP.rotationDegrees(s * 30.0f));
                poseStack.mulPose(axisSigned(s, s * -80.0f));
                poseStack.mulPose(Axis.YP.rotationDegrees(s * 60.0f));
            }
            case "Мод 7" -> {
                // Ss.java
                applyVanillaArm(poseStack, s, 0.0f);
                poseStack.translate(0.0f, 0.0f, -(0.4f + animPower * 0.2f));
                poseStack.scale(1.0f, 1.0f, animPower + 1.0f);
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0f));
            }
            case "Мод 8" -> {
                // Sf.java
                poseStack.translate(s * 0.56f, -0.52f, -0.72f);
                float deg;
                if (spinning != null && spinning.enabled()) {
                    float denom = Math.max(1.0f, 10.0f - (speed - 1.0f));
                    Minecraft mc = Minecraft.getInstance();
                    float ticks = (mc.player != null ? mc.player.tickCount : (Util.getMillis() / 50.0f)) + partialTick;
                    deg = (ticks * 25.0f / denom) % 360.0f;
                } else {
                    deg = swingProgress * 360.0f;
                }
                poseStack.mulPose(Axis.XN.rotationDegrees(deg));
            }
            case "Мод 9" -> {
                // SE.java
                applySwingArm(poseStack, s, swingProgress);
                applyVanillaArm(poseStack, s, 0.0f);
                applyVanillaAttack(poseStack, s, swingProgress);
            }
            case "Мод 10" -> {
                // SZ.java
                applySwingArm(poseStack, s, swingProgress);
                applyVanillaArm(poseStack, s, equipProgress);
                applyVanillaAttack(poseStack, s, swingProgress);
            }
            case "Мод 11" -> {
                // Sn.java
                applyVanillaArm(poseStack, s, equipProgress * 0.2f);
                poseStack.mulPose(Axis.XN.rotationDegrees(90.0f * Math.min(animPower / 0.7f, 1.0f)));
                float s2 = Math.max((animPower - 0.7f) / 0.3f, 0.0f);
                poseStack.scale(1.0f, 1.0f + 0.1f * s2, 1.0f);
                poseStack.translate(0.0f, 0.5f * s2, 0.0f);
            }
            default -> {
                // Si.java (vanilla)
                applyVanillaArm(poseStack, s, equipProgress);
                applyVanillaAttack(poseStack, s, swingProgress);
            }
        }
    }

    private static void applySwingArm(PoseStack poseStack, int s, float swingProgress) {
        float x = -0.4f * Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
        float y = 0.2f * Mth.sin(Mth.sqrt(swingProgress) * ((float) Math.PI * 2.0f));
        float z = -0.2f * Mth.sin(swingProgress * (float) Math.PI);
        poseStack.translate(s * x, y, z);
    }

    private static void applyVanillaArm(PoseStack poseStack, int s, float equip) {
        poseStack.translate(s * 0.56f, -0.52f + equip * -0.6f, -0.72f);
    }

    private static void applyVanillaAttack(PoseStack poseStack, int s, float swing) {
        float f = Mth.sin(swing * swing * (float) Math.PI);
        poseStack.mulPose(Axis.YP.rotationDegrees(s * (45.0f + f * -20.0f)));
        float g = Mth.sin(Mth.sqrt(swing) * (float) Math.PI);
        poseStack.mulPose(Axis.ZP.rotationDegrees(s * g * -20.0f));
        poseStack.mulPose(Axis.XP.rotationDegrees(g * -80.0f));
        poseStack.mulPose(Axis.YP.rotationDegrees(s * -45.0f));
    }

    private static org.joml.Quaternionf axisSigned(int sign, float deg) {
        return (sign == -1 ? Axis.XN : Axis.XP).rotationDegrees(deg);
    }

    public static boolean handsEnabled() {
        return handsModule != null && handsModule.enabled();
    }

    public static RenderTarget overrideMainRenderTarget() {
        return overrideMainTarget;
    }

    public static boolean beginHandsCapture(Minecraft mc) {
        overrideMainTarget = null;
        if (!handsEnabled() || mc == null) {
            return false;
        }
        RenderTarget main = mc.getMainRenderTarget();
        if (main == null || main.width <= 0 || main.height <= 0) {
            return false;
        }
        if (handsTarget == null) {
            handsTarget = new TextureTarget("nursultan_hands", main.width, main.height, true);
        } else if (handsTarget.width != main.width || handsTarget.height != main.height) {
            handsTarget.resize(main.width, main.height);
        }
        if (handsBgTarget == null) {
            handsBgTarget = new TextureTarget("nursultan_hands_bg", main.width, main.height, false);
        } else if (handsBgTarget.width != main.width || handsBgTarget.height != main.height) {
            handsBgTarget.resize(main.width, main.height);
        }
        if (handsTarget.getColorTexture() == null || handsTarget.getDepthTexture() == null || main.getColorTexture() == null || handsBgTarget.getColorTexture() == null) {
            return false;
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(main.getColorTexture(), handsBgTarget.getColorTexture(), 0, 0, 0, 0, 0, main.width, main.height);
        encoder.clearColorAndDepthTextures(handsTarget.getColorTexture(), 0x00000000, handsTarget.getDepthTexture(), 1.0);
        overrideMainTarget = handsTarget;
        return true;
    }

    public static void endHandsCapture(Minecraft mc) {
        if (overrideMainTarget == null) {
            return;
        }
        overrideMainTarget = null;
        if (mc == null || handsTarget == null || handsTarget.getColorTextureView() == null) {
            return;
        }
        RenderTarget main = mc.getMainRenderTarget();
        if (main == null || main.getColorTextureView() == null) {
            return;
        }
        if (handsGlassPipeline == null) {
            handsGlassPipeline = net.minecraft.client.renderer.RenderPipelines.register(
                RenderPipeline.builder()
                    .withLocation(VisualUi.nursultan("pipeline/hands_glass"))
                    .withVertexShader("core/screenquad")
                    .withFragmentShader(VisualUi.nursultan("core/hands_glass"))
                    .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withSampler("Sampler1")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                    .build()
            );
        }

        int argb = handsColor != null ? handsColor.argb() : -7694081;
        float a = ((argb >>> 24) & 0xFF) / 255.0f;
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float g = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        float mixVal = textureMix != null ? (float) textureMix.number() : 0.5f;

        GpuTextureView blurView = handsBgTarget != null ? handsBgTarget.getColorTextureView() : null;
        if (blurView == null) {
            return;
        }
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        var slice = RenderSystem.getDynamicUniforms().writeTransform(
            new Matrix4f(),
            new Vector4f(r, g, b, Math.max(0.2f, a)),
            new Vector3f(mixVal, 0.0f, 0.0f),
            new Matrix4f()
        );
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass pass = encoder.createRenderPass(() -> "nursultan_hands_glass", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(handsGlassPipeline);
            pass.setUniform("DynamicTransforms", slice);
            pass.bindTexture("Sampler0", handsTarget.getColorTextureView(), sampler);
            pass.bindTexture("Sampler1", blurView, sampler);
            pass.draw(0, 3);
        }
    }
}
