package ru.nursultan.port.extra;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import ru.nursultan.port.Modules;

/** BoatFly (полёт на лодке), RocketFly (разгон на элитрах) и GodMode (только в своём мире). */
public final class MovementExtras {
    private static Modules.Entry boatFly;
    private static Modules.Option boatSpeed;
    private static Modules.Option boatVertical;
    private static Modules.Entry rocketFly;
    private static Modules.Option rocketPower;
    private static Modules.Entry godMode;
    private static boolean godApplied;
    private static boolean godWarned;

    private MovementExtras() {
    }

    public static void init() {
        boatFly = Modules.implement("BoatFly");
        boatSpeed = boatFly.number("speed", "Скорость", 1.0, 0.2, 4.0, 0.1);
        boatVertical = boatFly.number("vertical", "Вертикальная скорость", 0.5, 0.1, 2.0, 0.1);
        rocketFly = Modules.implement("RocketFly");
        rocketPower = rocketFly.number("power", "Сила разгона", 1.0, 0.3, 3.0, 0.1);
        godMode = Modules.implement("GodMode");
        ClientTickEvents.END_CLIENT_TICK.register(MovementExtras::onTick);
    }

    private static void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.screen != null) {
            godApplied = false;
            return;
        }
        boatTick(mc);
        rocketTick(mc);
        godTick(mc);
    }

    private static void boatTick(Minecraft mc) {
        if (boatFly == null || !boatFly.enabled()) {
            return;
        }
        Entity vehicle = mc.player.getVehicle();
        if (vehicle == null || !isBoat(vehicle)) {
            return;
        }
        var o = mc.options;
        double forward = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
        double strafe = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0);
        double yaw = Math.toRadians(mc.player.getYRot());
        double mx = -Math.sin(yaw) * forward + Math.cos(yaw) * strafe;
        double mz = Math.cos(yaw) * forward + Math.sin(yaw) * strafe;
        double len = Math.hypot(mx, mz);
        double speed = boatSpeed.number();
        if (len > 0.0) {
            mx = mx / len * speed;
            mz = mz / len * speed;
        }
        double vy = 0.0;
        if (o.keyJump.isDown()) {
            vy = boatVertical.number();
        } else if (o.keyShift.isDown()) {
            vy = -boatVertical.number();
        }
        vehicle.setDeltaMovement(mx, vy, mz);
        vehicle.setYRot(mc.player.getYRot());
    }

    private static boolean isBoat(Entity entity) {
        String path = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
        return path.contains("boat") || path.contains("raft");
    }

    private static void rocketTick(Minecraft mc) {
        if (rocketFly == null || !rocketFly.enabled() || !mc.player.isFallFlying()) {
            return;
        }
        if (!mc.options.keyUp.isDown() && !mc.options.keyJump.isDown()) {
            return;
        }
        Vec3 look = mc.player.getLookAngle();
        Vec3 motion = mc.player.getDeltaMovement();
        double target = 1.5 * rocketPower.number();
        double k = 0.15;
        mc.player.setDeltaMovement(
            motion.x + (look.x * target - motion.x) * k,
            motion.y + (look.y * target - motion.y) * k,
            motion.z + (look.z * target - motion.z) * k);
    }

    /** Неуязвимость возможна только когда сервер встроен в игру (одиночный мир или LAN). */
    private static void godTick(Minecraft mc) {
        if (godMode == null) {
            return;
        }
        var server = mc.getSingleplayerServer();
        if (godMode.enabled()) {
            if (server == null) {
                if (!godWarned) {
                    ExtraCommands.say("§cGodMode работает только в одиночной игре или в своём мире. На чужих серверах клиент не может сделать тебя неуязвимым.");
                    godWarned = true;
                }
                return;
            }
            if (!godApplied) {
                setInvulnerable(mc, true);
                godApplied = true;
            }
        } else {
            godWarned = false;
            if (godApplied) {
                setInvulnerable(mc, false);
                godApplied = false;
            }
        }
    }

    private static void setInvulnerable(Minecraft mc, boolean value) {
        var server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        java.util.UUID id = mc.player.getUUID();
        server.execute(() -> {
            var serverPlayer = server.getPlayerList().getPlayer(id);
            if (serverPlayer != null) {
                serverPlayer.setInvulnerable(value);
            }
        });
    }
}
