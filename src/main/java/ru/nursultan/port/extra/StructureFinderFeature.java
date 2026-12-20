package ru.nursultan.port.extra;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import ru.nursultan.port.Modules;

/** StructureFinder: ищет в загруженных чанках деревни, данжи и другие постройки и показывает их координаты. */
public final class StructureFinderFeature {
    private record Found(String type, BlockPos pos) {
    }

    private static Modules.Entry module;
    private static Modules.Option radius;
    private static Modules.Option announce;
    private static final Map<Long, Found> FOUND = new LinkedHashMap<>();
    private static int ticks;

    private StructureFinderFeature() {
    }

    public static void init() {
        module = Modules.implement("StructureFinder");
        radius = module.number("radius", "Радиус (чанки)", 12, 4, 24, 1);
        announce = module.bool("announce", "Писать в чат", true);
        module.action("list", "Показать найденное", StructureFinderFeature::printAll);
        ClientTickEvents.END_CLIENT_TICK.register(StructureFinderFeature::onTick);
    }

    private static String classify(Block block) {
        if (block == Blocks.BELL) {
            return "Деревня";
        }
        if (block == Blocks.SPAWNER) {
            return "Данж / спаунер";
        }
        if (block == Blocks.TRIAL_SPAWNER) {
            return "Камера испытаний";
        }
        if (block == Blocks.SCULK_SHRIEKER) {
            return "Древний город";
        }
        return null;
    }

    private static int mergeDistance(String type) {
        return type.startsWith("Деревня") ? 96 : type.startsWith("Данж") ? 12 : 48;
    }

    private static void onTick(Minecraft mc) {
        if (module == null || !module.enabled() || mc.player == null || mc.level == null) {
            if (mc.level == null) {
                FOUND.clear();
            }
            return;
        }
        if (++ticks % 40 != 0) {
            return;
        }
        int r = (int) Math.round(radius.number());
        int pcx = mc.player.blockPosition().getX() >> 4;
        int pcz = mc.player.blockPosition().getZ() >> 4;
        for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (var entity : new ArrayList<>(chunk.getBlockEntities().values())) {
                    String type = classify(entity.getBlockState().getBlock());
                    if (type != null) {
                        register(mc, type, entity.getBlockPos());
                    }
                }
            }
        }
    }

    private static void register(Minecraft mc, String type, BlockPos pos) {
        int merge = mergeDistance(type);
        for (Found known : FOUND.values()) {
            if (known.type().equals(type) && known.pos().distSqr(pos) < (double) merge * merge) {
                return;
            }
        }
        FOUND.put(pos.asLong(), new Found(type, pos));
        if (announce.enabled()) {
            say(mc, line(mc, new Found(type, pos)));
        }
    }

    private static String line(Minecraft mc, Found f) {
        double distance = Math.sqrt(mc.player.blockPosition().distSqr(f.pos()));
        return "§a" + f.type() + "§f: §a" + f.pos().getX() + " " + f.pos().getY() + " " + f.pos().getZ()
            + " §7(" + Math.round(distance) + " блоков)";
    }

    private static void say(Minecraft mc, String text) {
        mc.player.displayClientMessage(Component.literal("§f[EzraDLC] " + text), false);
    }

    private static void printAll() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (FOUND.isEmpty()) {
            say(mc, "§7Пока ничего не найдено. Походи по миру: ищу только в загруженных чанках.");
            return;
        }
        List<Found> sorted = new ArrayList<>(FOUND.values());
        sorted.sort((a, b) -> Double.compare(a.pos().distSqr(mc.player.blockPosition()), b.pos().distSqr(mc.player.blockPosition())));
        for (Found f : sorted) {
            say(mc, line(mc, f));
        }
    }
}
