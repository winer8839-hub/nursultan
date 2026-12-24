package ru.nursultan.port.ui;

import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import ru.nursultan.port.Modules;

/** Shows timed lines from the .lrc file next to the playing track. */
public final class WorldLyricsFeature {
    private static final Pattern LINE = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)](.*)");
    private static final TreeMap<Float, String> lines = new TreeMap<>();
    private static Modules.Entry module;
    private static Modules.Option place, size;
    private static Path loaded;
    private static Float shown;
    private static Vec3 anchor;

    public static void init() {
        module = Modules.implement("WorldLyrics");
        place = module.choice("place", "Где показывать", "В мире", "В мире", "На экране");
        size = module.number("size", "Размер", 24, 16, 48, 2);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nursultan", "world_lyrics"), (g, delta) -> render(g));
    }

    private static void load(Path track) {
        loaded = track;
        lines.clear();
        shown = null;
        String name = track.getFileName().toString();
        Path lrc = track.resolveSibling(name.substring(0, name.lastIndexOf('.')) + ".lrc");
        if (!Files.isRegularFile(lrc)) return;
        try {
            for (String row : Files.readAllLines(lrc)) {
                var m = LINE.matcher(row.trim());
                if (m.matches()) lines.put(Integer.parseInt(m.group(1)) * 60 + Float.parseFloat(m.group(2)), m.group(3).trim());
            }
        } catch (Exception ignored) {}
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Path track = MusicFeature.track();
        if (!module.enabled() || mc.player == null || mc.screen != null || track == null) return;
        if (!track.equals(loaded)) load(track);
        if (lines.isEmpty()) {
            UiFont.medium(16).draw(g, "WorldLyrics: нет файла .lrc для этой песни", 4, g.guiHeight() - 40, 0xFFFFFFFF);
            return;
        }
        var line = lines.floorEntry(MusicFeature.position());
        if (line == null || line.getValue().isEmpty()) return;
        if (!line.getKey().equals(shown) || anchor == null || anchor.distanceToSqr(mc.player.getEyePosition()) > 144) {
            shown = line.getKey();
            Vec3 look = mc.player.getLookAngle();
            anchor = mc.player.getEyePosition().add(new Vec3(look.x, 0, look.z).normalize().scale(5)).add(0, .6, 0);
        }
        float x = g.guiWidth() / 2f, y = g.guiHeight() * .72f;
        if (place.value().equals("В мире")) {
            var p = mc.gameRenderer.projectPointToScreen(anchor);
            if (p.z <= -1 || p.z >= 1 || !Double.isFinite(p.x) || !Double.isFinite(p.y)) return;
            x = (float) ((p.x + 1) * g.guiWidth() / 2);
            y = (float) ((1 - p.y) * g.guiHeight() / 2);
        }
        UiFont font = UiFont.bold((int) size.number());
        float left = x - font.width(line.getValue()) / 2;
        font.draw(g, line.getValue(), left + 1, y + 1, 0xFF000000);
        font.draw(g, line.getValue(), left, y, 0xFFFFFFFF);
    }
}
