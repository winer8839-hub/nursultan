package ru.nursultan.port.extra;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import ru.nursultan.port.Modules;

/** FakePlayer: фейковый игрок рядом с тобой. Виден только тебе, на сервер ничего не отправляется. */
public final class FakePlayerFeature {
    private static Modules.Entry module;
    private static Modules.Option follow;
    private static RemotePlayer fake;
    private static ClientLevel fakeLevel;
    private static String name = "EzraBot";

    private FakePlayerFeature() {
    }

    public static void init() {
        module = Modules.implement("FakePlayer");
        follow = module.bool("follow", "Следовать за мной", false);
        ClientTickEvents.END_CLIENT_TICK.register(FakePlayerFeature::onTick);
    }

    /** Вызывается командой .fakeplayer [ник]. */
    static void command(String nick) {
        if (module == null) {
            return;
        }
        if (nick != null) {
            name = nick;
        }
        Minecraft mc = Minecraft.getInstance();
        if (fake != null) {
            remove(mc);
        }
        if (!module.enabled()) {
            module.toggle();
        }
        ExtraCommands.say("§7Фейковый игрок §f" + name + "§7 создан. Выключить: модуль FakePlayer.");
    }

    private static void onTick(Minecraft mc) {
        if (mc.level != fakeLevel) {
            fake = null;
            fakeLevel = mc.level;
        }
        boolean on = module != null && module.enabled() && mc.player != null && mc.level != null;
        if (on && fake == null) {
            spawn(mc);
        } else if (!on && fake != null) {
            remove(mc);
        }
        if (fake != null && follow.enabled()) {
            double yaw = Math.toRadians(mc.player.getYRot());
            fake.setPos(mc.player.getX() + Math.sin(yaw) * 2.0, mc.player.getY(), mc.player.getZ() - Math.cos(yaw) * 2.0);
            fake.setYRot(mc.player.getYRot());
            fake.setYHeadRot(mc.player.getYRot());
            fake.yBodyRot = mc.player.getYRot();
        }
    }

    private static void spawn(Minecraft mc) {
        RemotePlayer entity = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), name));
        entity.setId(-4242);
        entity.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        entity.setYRot(mc.player.getYRot());
        entity.setXRot(mc.player.getXRot());
        entity.setYHeadRot(mc.player.getYRot());
        entity.yBodyRot = mc.player.getYRot();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            entity.setItemSlot(slot, mc.player.getItemBySlot(slot).copy());
        }
        mc.level.addEntity(entity);
        fake = entity;
    }

    private static void remove(Minecraft mc) {
        if (mc.level != null && fake != null) {
            mc.level.removeEntity(fake.getId(), Entity.RemovalReason.DISCARDED);
        }
        fake = null;
    }
}
