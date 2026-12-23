package ru.nursultan.port.fake;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ru.nursultan.port.Modules;
import ru.nursultan.port.ui.VisualUi;

/** Fake-Item: Phone (значок в инвентаре), Pistol и AK47 (визуальное оружие: выстрелы, отдача, прицел). Урона нет. */
public final class FakeItems {
    private static final class Gun {
        final String name;
        final int mag;
        final int cooldown;
        final boolean auto;
        final float kick;
        final float spread;
        final int reload;
        final float pitch;
        int ammo;
        Modules.Entry module;
        Modules.Option aimFov;
        Modules.Option sound;

        Gun(String name, int mag, int cooldown, boolean auto, float kick, float spread, int reload, float pitch) {
            this.name = name;
            this.mag = mag;
            this.cooldown = cooldown;
            this.auto = auto;
            this.kick = kick;
            this.spread = spread;
            this.reload = reload;
            this.pitch = pitch;
            this.ammo = mag;
        }
    }

    private static final Gun PISTOL = new Gun("Pistol", 12, 8, false, 1.5f, 0.008f, 40, 1.9f);
    private static final Gun AK = new Gun("AK-47", 30, 2, true, 0.9f, 0.03f, 55, 1.5f);

    private static Modules.Entry phone;
    private static Modules.Option phoneIcon;
    private static int cd;
    private static int reloading;
    private static int flash;
    private static int hitMarker;
    private static float aim;
    private static float recoil;
    private static boolean wasDown;
    private static Integer savedFov;
    private static Gun lastGun;

    private FakeItems() {
    }

    public static void init() {
        phone = Modules.implement("Phone");
        phoneIcon = phone.bool("icon", "Значок в инвентаре", true);
        phone.action("open", "Открыть телефон", FakeItems::openPhone);
        for (Gun gun : List.of(PISTOL, AK)) {
            gun.module = Modules.implement(gun == PISTOL ? "Pistol" : "AK47");
            gun.aimFov = gun.module.number("aimFov", "FOV прицела", gun == PISTOL ? 50 : 42, 20, 80, 1);
            gun.sound = gun.module.bool("sound", "Звук выстрела", true);
            gun.module.action("reload", "Перезарядить", () -> startReload(gun));
        }
        ClientTickEvents.END_CLIENT_TICK.register(FakeItems::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, VisualUi.nursultan("fake_items"), FakeItems::render);

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
            active() != null && world.isClientSide() ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
            active() != null && world.isClientSide() ? InteractionResult.FAIL : InteractionResult.PASS);
        UseItemCallback.EVENT.register((player, world, hand) ->
            active() != null && world.isClientSide() ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, world, hand, hit) ->
            active() != null && world.isClientSide() ? InteractionResult.FAIL : InteractionResult.PASS);

        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen)) {
                return;
            }
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> drawPhoneIcon(g, s.width, s.height, mx, my));
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                if (event.button() == 0 && phoneIconEnabled() && overIcon(s.width, s.height, event.x(), event.y())) {
                    openPhone();
                    return false;
                }
                return true;
            });
        });
    }

    // ------------------------------------------------------------ phone

    private static boolean phoneIconEnabled() {
        return phone != null && phone.enabled() && phoneIcon.enabled();
    }

    private static int iconX(int w) {
        return (w - 176) / 2 - 28;
    }

    private static int iconY(int h) {
        return (h - 166) / 2 + 8;
    }

    private static boolean overIcon(int w, int h, double mx, double my) {
        return mx >= iconX(w) && mx < iconX(w) + 22 && my >= iconY(h) && my < iconY(h) + 22;
    }

    private static void drawPhoneIcon(GuiGraphics g, int w, int h, int mx, int my) {
        if (!phoneIconEnabled()) {
            return;
        }
        int x = iconX(w);
        int y = iconY(h);
        boolean hover = overIcon(w, h, mx, my);
        g.fill(x, y, x + 22, y + 22, 0xFF373737);
        g.fill(x + 1, y + 1, x + 21, y + 21, hover ? 0xFF8B8B8B : 0xFF555555);
        g.fill(x + 7, y + 3, x + 15, y + 19, 0xFF15151A);
        g.fill(x + 8, y + 5, x + 14, y + 16, 0xFF3C7BFF);
        g.fill(x + 10, y + 17, x + 12, y + 18, 0xFFCCCCCC);
        if (hover) {
            g.drawString(Minecraft.getInstance().font, "Телефон", x, y - 10, 0xFFFFFFFF, true);
        }
    }

    private static void openPhone() {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.setScreen(new PhoneScreen()));
    }

    // ------------------------------------------------------------ guns

    private static Gun active() {
        if (AK.module != null && AK.module.enabled()) {
            return AK;
        }
        if (PISTOL.module != null && PISTOL.module.enabled()) {
            return PISTOL;
        }
        return null;
    }

    private static void startReload(Gun gun) {
        if (reloading == 0 && gun.ammo < gun.mag) {
            reloading = gun.reload;
        }
    }

    private static void restoreFov(Minecraft mc) {
        if (savedFov != null) {
            mc.options.fov().set(savedFov);
            savedFov = null;
        }
    }

    private static void tick(Minecraft mc) {
        Gun gun = active();
        if (gun == null || mc.player == null || mc.level == null) {
            if (mc.options != null) {
                restoreFov(mc);
            }
            aim = 0.0f;
            return;
        }
        if (gun != lastGun) {
            lastGun = gun;
            reloading = 0;
            cd = 0;
        }
        if (mc.screen != null) {
            wasDown = false;
            return;
        }
        boolean aiming = mc.options.keyUse.isDown();
        aim = Mth.clamp(aim + (aiming ? 0.25f : -0.25f), 0.0f, 1.0f);
        if (aim > 0.01f) {
            if (savedFov == null) {
                savedFov = mc.options.fov().get();
            }
            int target = Math.round(Mth.lerp(aim, savedFov, (float) gun.aimFov.number()));
            int clamped = Mth.clamp(target, 30, 110);
            if (mc.options.fov().get() != clamped) {
                mc.options.fov().set(clamped);
            }
        } else {
            restoreFov(mc);
        }
        if (cd > 0) {
            cd--;
        }
        if (flash > 0) {
            flash--;
        }
        if (hitMarker > 0) {
            hitMarker--;
        }
        if (reloading > 0) {
            if (--reloading == 0) {
                gun.ammo = gun.mag;
            }
            wasDown = mc.options.keyAttack.isDown();
            return;
        }
        boolean down = mc.options.keyAttack.isDown();
        boolean trigger = gun.auto ? down : down && !wasDown;
        wasDown = down;
        if (!trigger || cd > 0) {
            return;
        }
        if (gun.ammo <= 0) {
            startReload(gun);
            return;
        }
        fire(mc, gun);
    }

    private static void fire(Minecraft mc, Gun gun) {
        var player = mc.player;
        gun.ammo--;
        cd = gun.cooldown;
        flash = 2;
        recoil = 1.0f;
        float spread = gun.spread * (1.0f - 0.7f * aim);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        var r = player.getRandom();
        Vec3 dir = look.add(r.nextGaussian() * spread, r.nextGaussian() * spread, r.nextGaussian() * spread).normalize();
        Vec3 end = eye.add(dir.scale(90.0));
        double maxDist = 90.0;
        BlockHitResult blockHit = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            maxDist = eye.distanceTo(blockHit.getLocation());
        }
        LivingEntity target = null;
        double best = maxDist;
        Vec3 hitPoint = null;
        for (LivingEntity entity : mc.level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1.0),
            e -> e != player && e.isAlive())) {
            Optional<Vec3> clip = entity.getBoundingBox().inflate(0.1).clip(eye, end);
            if (clip.isPresent()) {
                double d = eye.distanceTo(clip.get());
                if (d < best) {
                    best = d;
                    target = entity;
                    hitPoint = clip.get();
                }
            }
        }
        for (double d = 2.0; d < best; d += 2.0) {
            Vec3 p = eye.add(dir.scale(d));
            mc.level.addParticle(ParticleTypes.CRIT, p.x, p.y - 0.08, p.z, 0.0, 0.0, 0.0);
        }
        if (target != null) {
            hitMarker = 6;
            for (int i = 0; i < 4; i++) {
                mc.level.addParticle(ParticleTypes.CRIT, hitPoint.x, hitPoint.y, hitPoint.z,
                    (r.nextDouble() - 0.5) * 0.3, r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.3);
            }
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ARROW_HIT_PLAYER, 1.2f, 0.5f));
        } else if (blockHit.getType() == HitResult.Type.BLOCK) {
            Vec3 p = blockHit.getLocation();
            mc.level.addParticle(ParticleTypes.SMOKE, p.x, p.y, p.z, 0.0, 0.02, 0.0);
            mc.level.addParticle(ParticleTypes.POOF, p.x, p.y, p.z, 0.0, 0.0, 0.0);
        }
        if (gun.sound.enabled()) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.FIREWORK_ROCKET_BLAST, gun.pitch, 0.8f));
        }
        float kick = gun.kick * (1.0f - 0.45f * aim);
        player.setXRot(Mth.clamp(player.getXRot() - kick, -90.0f, 90.0f));
        player.setYRot(player.getYRot() + (float) (r.nextGaussian() * kick * 0.25));
    }

    // ------------------------------------------------------------ hud

    private static void rect(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    private static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Gun gun = active();
        if (gun == null || mc.player == null || mc.options.hideGui) {
            return;
        }
        recoil *= 0.82f;
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int cx = sw / 2;
        int cy = sh / 2;
        if (aim > 0.02f) {
            int a = Math.round(150 * aim);
            int band = Math.round(Math.min(sw, sh) * 0.22f * aim);
            g.fill(0, 0, sw, band, a << 24);
            g.fill(0, sh - band, sw, sh, a << 24);
            g.fill(0, band, band, sh - band, a << 24);
            g.fill(sw - band, band, sw, sh - band, a << 24);
            g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFF3030);
        }
        if (hitMarker > 0) {
            int c = (Math.min(255, hitMarker * 60) << 24) | 0xFFFFFF;
            for (int k = 4; k <= 8; k++) {
                g.fill(cx + k, cy + k, cx + k + 1, cy + k + 1, c);
                g.fill(cx - k - 1, cy + k, cx - k, cy + k + 1, c);
                g.fill(cx + k, cy - k - 1, cx + k + 1, cy - k, c);
                g.fill(cx - k - 1, cy - k - 1, cx - k, cy - k, c);
            }
        }
        float f = Mth.clamp(sw / 150.0f, 1.6f, 3.2f);
        float gunW = (gun == AK ? 62 : 24) * f;
        float baseX = Mth.lerp(aim, sw - gunW - 8 * f, cx - gunW * 0.35f);
        float baseY = Mth.lerp(aim, sh - 20 * f - 12, sh - 17 * f);
        float shakeX = recoil * 5.0f * f * 0.3f;
        g.pose().pushMatrix();
        g.pose().translate(baseX + shakeX, baseY + recoil * 2.0f);
        g.pose().scale(f, f);
        if (gun == AK) {
            rect(g, 0, 3, 14, 2, 0xFF222226);
            rect(g, 14, 2, 14, 5, 0xFF7A4A24);
            rect(g, 14, 0, 30, 2, 0xFF55555E);
            rect(g, 28, 2, 16, 5, 0xFF3A3A40);
            rect(g, 30, 7, 5, 10, 0xFF2A2A30);
            rect(g, 33, 15, 4, 4, 0xFF2A2A30);
            rect(g, 40, 7, 5, 9, 0xFF6A3E1E);
            rect(g, 44, 2, 16, 6, 0xFF7A4A24);
            rect(g, 2, 1, 1, 2, 0xFFCCCCCC);
            if (flash > 0) {
                rect(g, -7, 1, 7, 5, 0xFFFFE070);
                rect(g, -4, 2, 4, 3, 0xFFFFFFFF);
            }
        } else {
            rect(g, 0, 0, 22, 5, 0xFF4A4A52);
            rect(g, 3, 1, 18, 1, 0xFF7C7C88);
            rect(g, 2, 5, 16, 3, 0xFF33333A);
            rect(g, 14, 8, 6, 12, 0xFF2A1F1A);
            rect(g, 10, 8, 4, 1, 0xFF22222A);
            rect(g, 10, 8, 1, 4, 0xFF22222A);
            rect(g, 2, -1, 2, 1, 0xFFCCCCCC);
            if (flash > 0) {
                rect(g, -7, -1, 7, 6, 0xFFFFE070);
                rect(g, -4, 0, 4, 4, 0xFFFFFFFF);
            }
        }
        g.pose().popMatrix();
        String text = reloading > 0 ? gun.name + "  Перезарядка..." : gun.name + "  " + gun.ammo + "/" + gun.mag;
        g.drawString(mc.font, text, sw - mc.font.width(text) - 6, sh - 14, reloading > 0 ? 0xFFFFD34A : 0xFFFFFFFF, true);
    }

    static boolean keyDown(Minecraft mc, int key) {
        return InputConstants.isKeyDown(mc.getWindow(), key);
    }
}
