package ru.nursultan.port.extra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import ru.nursultan.port.Modules;

/** BigPlayer, SmallPlayer и CustomPlayerModel: визуально меняют размер и пропорции игроков (только у тебя на экране). */
public final class PlayerModelTweaks {
    private static Modules.Entry big;
    private static Modules.Option bigScale;
    private static Modules.Option bigOnlyMe;
    private static Modules.Entry small;
    private static Modules.Option smallScale;
    private static Modules.Option smallOnlyMe;
    private static Modules.Entry custom;
    private static Modules.Option customMode;
    private static Modules.Option customOnlyMe;

    private PlayerModelTweaks() {
    }

    public static void init() {
        big = Modules.implement("BigPlayer");
        bigScale = big.number("scale", "Размер", 1.6, 1.1, 3.0, 0.1);
        bigOnlyMe = big.bool("onlyMe", "Только я", true);
        small = Modules.implement("SmallPlayer");
        smallScale = small.number("scale", "Размер", 0.6, 0.3, 0.95, 0.05);
        smallOnlyMe = small.bool("onlyMe", "Только я", true);
        custom = Modules.implement("CustomPlayerModel");
        customMode = custom.number("mode", "Модель: 1 Чиби, 2 Большая голова, 3 Тонкий, 4 Большие руки, 5 Маленькая голова, 6 Широкий", 1, 1, 6, 1);
        customOnlyMe = custom.bool("onlyMe", "Только я", true);
    }

    private static Player player(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        Entity entity = mc.level.getEntity(entityId);
        return entity instanceof Player p ? p : null;
    }

    private static boolean inScope(Player player, boolean onlyMe) {
        return !onlyMe || player == Minecraft.getInstance().player;
    }

    /** Общий масштаб игрока для рендера (1.0 = без изменений). */
    public static float scaleFor(int entityId) {
        if (big == null) {
            return 1.0f;
        }
        Player player = player(entityId);
        if (player == null) {
            return 1.0f;
        }
        float scale = 1.0f;
        if (big.enabled() && inScope(player, bigOnlyMe.enabled())) {
            scale *= (float) bigScale.number();
        }
        if (small.enabled() && inScope(player, smallOnlyMe.enabled())) {
            scale *= (float) smallScale.number();
        }
        return scale;
    }

    private static void set(ModelPart part, float x, float y, float z) {
        part.xScale = x;
        part.yScale = y;
        part.zScale = z;
    }

    /** Меняет пропорции частей тела модели игрока. */
    public static void applyModel(HumanoidModel<?> model, int entityId) {
        if (custom == null) {
            return;
        }
        Player player = player(entityId);
        if (player == null) {
            return;
        }
        boolean on = custom.enabled() && inScope(player, customOnlyMe.enabled());
        int mode = on ? (int) Math.round(customMode.number()) : 0;
        float hx = 1, hy = 1, hz = 1;
        float bx = 1, by = 1, bz = 1;
        float ax = 1, ay = 1, az = 1;
        float lx = 1, ly = 1, lz = 1;
        switch (mode) {
            case 1 -> {
                hx = 1.7f; hy = 1.7f; hz = 1.7f;
                bx = 0.85f; by = 0.85f; bz = 0.85f;
                ax = 0.85f; ay = 0.85f; az = 0.85f;
                lx = 0.85f; ly = 0.85f; lz = 0.85f;
            }
            case 2 -> {
                hx = 2.0f; hy = 2.0f; hz = 2.0f;
            }
            case 3 -> {
                bx = 0.75f; bz = 0.75f;
                ax = 0.7f; az = 0.7f;
                lx = 0.7f; lz = 0.7f;
            }
            case 4 -> {
                ax = 1.5f; ay = 1.5f; az = 1.5f;
            }
            case 5 -> {
                hx = 0.55f; hy = 0.55f; hz = 0.55f;
            }
            case 6 -> {
                bx = 1.4f;
                ax = 1.3f;
                lx = 1.2f;
            }
            default -> {
            }
        }
        set(model.head, hx, hy, hz);
        set(model.body, bx, by, bz);
        set(model.rightArm, ax, ay, az);
        set(model.leftArm, ax, ay, az);
        set(model.rightLeg, lx, ly, lz);
        set(model.leftLeg, lx, ly, lz);
        model.hat.copyFrom(model.head);
    }
}
