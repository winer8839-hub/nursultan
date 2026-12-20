package ru.nursultan.port.extra;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import ru.nursultan.port.Modules;

/** DeathPoint: пишет в чат (только для вас) координаты места смерти. */
public final class DeathPointFeature {
    private static Modules.Entry module;
    private static Modules.Option showDimension;
    private static boolean wasDead;

    private DeathPointFeature() {
    }

    public static void init() {
        module = Modules.implement("DeathPoint");
        showDimension = module.bool("dimension", "Показывать измерение", true);
        ClientTickEvents.END_CLIENT_TICK.register(DeathPointFeature::onTick);
    }

    private static void onTick(Minecraft mc) {
        if (module == null || mc.player == null || mc.level == null) {
            wasDead = false;
            return;
        }
        boolean dead = mc.player.isDeadOrDying();
        if (dead && !wasDead && module.enabled()) {
            var pos = mc.player.blockPosition();
            String text = "§a[DeathPoint]§f Вы погибли: §a" + pos.getX() + " " + pos.getY() + " " + pos.getZ();
            if (showDimension.enabled()) {
                text += " §7(" + mc.level.dimension().identifier().getPath() + ")";
            }
            mc.player.displayClientMessage(Component.literal(text), false);
        }
        wasDead = dead;
    }
}
