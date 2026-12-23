package ru.nursultan.port.visual;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import ru.nursultan.port.Modules;
import ru.nursultan.port.ui.VisualUi;

/**
 * Визуальные функции по мотивам клиента друга (оригинал был под 26.2 и Windows):
 * TntTimer (таймер над взрывающимся TNT) и AttackEffect (вспышка, росчерк и удар при атаке).
 */
public final class ExtraVisuals {
    private static Modules.Entry tnt;
    private static Modules.Option tntScale;
    private static Modules.Entry attack;
    private static Modules.Option flashOn;
    private static Modules.Option slashOn;
    private static Modules.Option impactOn;
    private static Modules.Option attackPower;
    private static long lastHit;

    private ExtraVisuals() {
    }

    public static void init() {
        tnt = Modules.implement("TntTimer");
        tntScale = tnt.number("scale", "Размер таймера", 1.0, 0.5, 2.5, 0.1);
        attack = Modules.implement("AttackEffect");
        flashOn = attack.bool("flash", "Вспышка", true);
        slashOn = attack.bool("slash", "Росчерк", false);
        impactOn = attack.bool("impact", "Удар", false);
        attackPower = attack.number("power", "Сила эффекта", 1.0, 0.2, 2.0, 0.1);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide() && attack != null && attack.enabled()) {
                lastHit = Util.getMillis();
            }
            return InteractionResult.PASS;
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, VisualUi.nursultan("extra_visuals"), ExtraVisuals::render);
    }

    private static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) {
            return;
        }
        try {
            renderTnt(mc, g, deltaTracker.getGameTimeDeltaPartialTick(true));
            renderAttack(mc, g);
        } catch (RuntimeException ignored) {
            // visuals must never crash the game
        }
    }

    private static void renderTnt(Minecraft mc, GuiGraphics g, float partialTick) {
        if (tnt == null || !tnt.enabled()) {
            return;
        }
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        Vec3 cam = VisualRender.cameraPos(mc);
        Matrix4f projView = VisualRender.createProjViewMatrix(mc, partialTick);
        if (projView == null) {
            return;
        }
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof PrimedTnt primed)) {
                continue;
            }
            double dist = cam.distanceTo(entity.position());
            if (dist > 64.0) {
                continue;
            }
            Vec3 world = VisualRender.interpolatedPos(entity, partialTick).add(0.0, 1.4, 0.0);
            VisualRender.ScreenPoint pt = VisualRender.project(world, cam, projView, sw, sh);
            if (pt == null) {
                continue;
            }
            float seconds = Math.max(0, primed.getFuse()) / 20.0f;
            String text = String.format(java.util.Locale.ROOT, "%.1fс", seconds);
            float urgency = Mth.clamp(1.0f - seconds / 4.0f, 0.0f, 1.0f);
            int color = 0xFF000000 | (Math.round(80 + 175 * urgency) << 16) | (Math.round(255 - 190 * urgency) << 8) | 70;
            float scale = Mth.clamp((float) (6.0 / Math.max(4.0, dist)), 0.55f, 1.4f) * (float) tntScale.number();
            var font = mc.font;
            int w = font.width(text);
            g.pose().pushMatrix();
            g.pose().translate(pt.x(), pt.y());
            g.pose().scale(scale, scale);
            g.fill(-w / 2 - 4, -2, w / 2 + 4, 11, 0xA0000000);
            g.fill(-w / 2 - 4, 11, -w / 2 - 4 + Math.round((w + 8) * (1.0f - urgency)), 12, color);
            g.drawString(font, text, -w / 2, 0, color, false);
            g.pose().popMatrix();
        }
    }

    private static void renderAttack(Minecraft mc, GuiGraphics g) {
        if (attack == null || !attack.enabled() || lastHit == 0L) {
            return;
        }
        float t = (Util.getMillis() - lastHit) / 350.0f;
        if (t >= 1.0f) {
            return;
        }
        float fade = (1.0f - t) * (float) attackPower.number();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int cx = sw / 2;
        int cy = sh / 2;
        if (flashOn.enabled()) {
            int a = Mth.clamp(Math.round(70.0f * fade * (1.0f - t)), 0, 140);
            g.fill(0, 0, sw, sh, (a << 24) | 0xFFFFFF);
        }
        if (slashOn.enabled()) {
            int a = Mth.clamp(Math.round(230.0f * fade), 0, 255);
            int reach = Math.round(90.0f * Math.min(1.0f, t * 4.0f));
            for (int i = -reach; i <= reach; i += 2) {
                int w = Math.max(1, 3 - Math.abs(i) / 30);
                g.fill(cx + i, cy - i, cx + i + w, cy - i + w, (a << 24) | 0xFFFFFF);
            }
        }
        if (impactOn.enabled()) {
            int a = Mth.clamp(Math.round(230.0f * fade), 0, 255);
            int d = Math.round(10.0f + 34.0f * t);
            int c = (a << 24) | 0xFFFFFF;
            g.fill(cx - d, cy - 1, cx - d + 8, cy + 1, c);
            g.fill(cx + d - 8, cy - 1, cx + d, cy + 1, c);
            g.fill(cx - 1, cy - d, cx + 1, cy - d + 8, c);
            g.fill(cx - 1, cy + d - 8, cx + 1, cy + d, c);
        }
    }
}
