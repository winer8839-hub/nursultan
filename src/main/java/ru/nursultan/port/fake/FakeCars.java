package ru.nursultan.port.fake;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.nursultan.port.Modules;
import ru.nursultan.port.ui.VisualUi;

/**
 * Fake-Cars: пока игрок сидит в лодке, её модель заменяется на Lamborghini или SportCar,
 * на счастливом гасте (Happy Ghast) появляется вертолёт с вращающимся винтом. Всё видно только тебе.
 */
public final class FakeCars {
    private static final class Visual {
        final String model;
        final ArmorStand body;
        ArmorStand rotor;
        float rotorAngle;

        Visual(String model, ArmorStand body) {
            this.model = model;
            this.body = body;
        }
    }

    private static final Map<Integer, Visual> VISUALS = new HashMap<>();
    private static Modules.Entry lambo;
    private static Modules.Option laHeight;
    private static Modules.Option laFlip;
    private static Modules.Option laOnlyMe;
    private static Modules.Entry sport;
    private static Modules.Option spHeight;
    private static Modules.Option spFlip;
    private static Modules.Entry heli;
    private static Modules.Option heHeight;
    private static Modules.Option heFlip;

    private FakeCars() {
    }

    public static void init() {
        lambo = Modules.implement("Lamborghini");
        laHeight = lambo.number("height", "Высота", -0.55, -3.0, 2.0, 0.05);
        laFlip = lambo.bool("flip", "Развернуть на 180°", false);
        laOnlyMe = lambo.bool("onlyMe", "Только я", true);
        sport = Modules.implement("SportCar");
        spHeight = sport.number("height", "Высота", -0.55, -3.0, 2.0, 0.05);
        spFlip = sport.bool("flip", "Развернуть на 180°", false);
        heli = Modules.implement("Helicopter");
        heHeight = heli.number("height", "Высота", -0.8, -4.0, 3.0, 0.05);
        heFlip = heli.bool("flip", "Развернуть на 180°", false);
        ClientTickEvents.END_CLIENT_TICK.register(FakeCars::tick);
    }

    /** Нужно ли скрыть настоящую модель этого существа (вместо неё рисуется наша). */
    public static boolean shouldHide(Entity entity) {
        return !VISUALS.isEmpty() && VISUALS.containsKey(entity.getId());
    }

    private static boolean hasRider(Minecraft mc, Entity vehicle) {
        for (Entity passenger : vehicle.getPassengers()) {
            if (passenger instanceof Player player && (!laOnlyMe.enabled() || player == mc.player)) {
                return true;
            }
        }
        return false;
    }

    private static void tick(Minecraft mc) {
        if (lambo == null) {
            return;
        }
        if (mc.level == null || mc.player == null) {
            VISUALS.clear();
            return;
        }
        boolean cars = lambo.enabled() || sport.enabled();
        boolean helis = heli.enabled();
        Set<Integer> active = new HashSet<>();
        if (cars || helis) {
            for (Entity entity : mc.level.entitiesForRendering()) {
                String path = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
                boolean boat = cars && (path.contains("boat") || path.contains("raft"));
                boolean ghast = helis && path.equals("happy_ghast");
                if ((!boat && !ghast) || entity.distanceTo(mc.player) > 80.0f || !hasRider(mc, entity)) {
                    continue;
                }
                String model = ghast ? "helicopter" : lambo.enabled() ? "lamborghini" : "sportcar";
                Visual visual = VISUALS.get(entity.getId());
                if (visual != null && !visual.model.equals(model)) {
                    remove(mc, visual);
                    VISUALS.remove(entity.getId());
                    visual = null;
                }
                if (visual == null) {
                    visual = spawn(mc, entity, model);
                    VISUALS.put(entity.getId(), visual);
                }
                active.add(entity.getId());
                update(visual, entity, ghast);
            }
        }
        Iterator<Map.Entry<Integer, Visual>> it = VISUALS.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (!active.contains(e.getKey())) {
                remove(mc, e.getValue());
                it.remove();
            }
        }
    }

    private static ArmorStand stand(Minecraft mc, String model, int id) {
        ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
        ItemStack stack = new ItemStack(Items.PAPER);
        stack.set(DataComponents.ITEM_MODEL, VisualUi.nursultan(model));
        stand.setItemSlot(EquipmentSlot.HEAD, stack);
        stand.setNoGravity(true);
        stand.setInvisible(true);
        stand.setId(id);
        mc.level.addEntity(stand);
        return stand;
    }

    private static Visual spawn(Minecraft mc, Entity vehicle, String model) {
        Visual visual = new Visual(model, stand(mc, model, -(1_000_000 + vehicle.getId() * 2)));
        if (model.equals("helicopter")) {
            visual.rotor = stand(mc, "rotor", -(1_000_001 + vehicle.getId() * 2));
        }
        return visual;
    }

    private static void remove(Minecraft mc, Visual visual) {
        if (mc.level == null) {
            return;
        }
        mc.level.removeEntity(visual.body.getId(), Entity.RemovalReason.DISCARDED);
        if (visual.rotor != null) {
            mc.level.removeEntity(visual.rotor.getId(), Entity.RemovalReason.DISCARDED);
        }
    }

    private static void update(Visual visual, Entity vehicle, boolean ghast) {
        boolean sportModel = visual.model.equals("sportcar");
        double height = ghast ? heHeight.number() : sportModel ? spHeight.number() : laHeight.number();
        boolean flip = ghast ? heFlip.enabled() : sportModel ? spFlip.enabled() : laFlip.enabled();
        float yaw = vehicle.getYRot() + (flip ? 180.0f : 0.0f);
        visual.body.setPos(vehicle.getX(), vehicle.getY() + height, vehicle.getZ());
        visual.body.setYRot(yaw);
        visual.body.setYHeadRot(yaw);
        visual.body.setYBodyRot(yaw);
        if (visual.rotor != null) {
            visual.rotorAngle += 55.0f;
            visual.rotor.setPos(vehicle.getX(), vehicle.getY() + height + 0.4, vehicle.getZ());
            visual.rotor.setYRot(visual.rotorAngle);
            visual.rotor.setYHeadRot(visual.rotorAngle);
            visual.rotor.setYBodyRot(visual.rotorAngle);
        }
    }
}
