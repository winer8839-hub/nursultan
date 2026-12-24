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
    private static Modules.Option place, size, shift;
    private static boolean untimed;
    private static Path loaded;
    private static Float shown;
    private static Vec3 anchor;

    public static void init() {
        module = Modules.implement("WorldLyrics");
        place = module.choice("place", "Где показывать", "В мире", "В мире", "На экране");
        size = module.number("size", "Размер", 24, 16, 48, 2);
        shift = module.number("shift", "Сдвиг текста, сек", 0, -30, 30, 0.5);
        module.action("paste", "Вставить текст из буфера", WorldLyricsFeature::paste);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nursultan", "world_lyrics"), (g, delta) -> render(g));
    }

    private static Path lrc(Path track) {
        String name = track.getFileName().toString();
        return track.resolveSibling(name.substring(0, name.lastIndexOf('.')) + ".lrc");
    }

    private static void say(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(net.minecraft.network.chat.Component.literal("[Lyrics] " + text), false);
    }

    private static void paste() {
        Path track = MusicFeature.track();
        String text = Minecraft.getInstance().keyboardHandler.getClipboard().strip();
        if (track == null) { say("Сначала включите Music"); return; }
        if (text.isEmpty()) { say("Буфер пуст: скопируйте текст песни"); return; }
        try {
            Files.createDirectories(lrc(track).getParent());
            Files.writeString(lrc(track), text);
            loaded = null;
            say("Текст сохранён");
        } catch (Exception e) { say("Не удалось сохранить текст"); }
    }

    private static void load(Path track) {
        loaded = track;
        lines.clear();
        shown = null;
        untimed = false;
        Path lrc = lrc(track);
        if (!Files.isRegularFile(lrc)) return;
        try {
            var plain = new ArrayList<String>();
            for (String raw : Files.readAllLines(lrc)) {
                String row = raw.replace("\uFEFF", "");
                if (!row.isBlank() && !row.strip().startsWith("[")) plain.add(row.strip());
                var m = LINE.matcher(row.trim());
                if (m.matches()) lines.put(Integer.parseInt(m.group(1)) * 60 + Float.parseFloat(m.group(2)), m.group(3).trim());
            }
            // Text without time marks is spread over the track; "shift" moves it into place.
            untimed = lines.isEmpty() && !plain.isEmpty();
            if (untimed) for (int i = 0; i < plain.size(); i++) lines.put((float) i / plain.size(), plain.get(i));
        } catch (Exception ignored) {}
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Path track = MusicFeature.track();
        if (!module.enabled() || mc.player == null || mc.screen != null) return;
        if (track == null) {
            UiFont.medium(16).draw(g, "WorldLyrics: включите Music", 4, g.guiHeight() - 40, 0xFFFFFFFF);
            return;
        }
        if (!track.equals(loaded)) load(track);
        if (lines.isEmpty()) {
            UiFont.medium(16).draw(g, "WorldLyrics: скопируйте текст и нажмите «Вставить»", 4, g.guiHeight() - 40, 0xFFFFFFFF);
            return;
        }
        float time = MusicFeature.position() - (float) shift.number();
        if (untimed) time = time / Math.max(1, MusicFeature.length());
        var line = lines.floorEntry(time);
        if (line == null || line.getValue().isEmpty()) return;
        if (!line.getKey().equals(shown) || anchor == null || anchor.distanceToSqr(mc.player.getEyePosition()) > 144) {
            shown = line.getKey();
            Vec3 look = mc.player.getLookAngle();
            anchor = mc.player.getEyePosition().add(new Vec3(look.x, 0, look.z).normalize().scale(5)).add(0, .6, 0);
        }
        float x = g.guiWidth() / 2f, y = g.guiHeight() * .72f;
        if (place.value().equals("В мире")) {
            var p = mc.gameRenderer.projectPointToScreen(anchor);
            // When the point is behind the player or off screen the line stays at the bottom.
            if (p.z > -1 && p.z < 1 && Math.abs(p.x) < .9 && Math.abs(p.y) < .9) {
                x = (float) ((p.x + 1) * g.guiWidth() / 2);
                y = (float) ((1 - p.y) * g.guiHeight() / 2);
            }
        }
        UiFont font = UiFont.bold((int) size.number());
        float left = x - font.width(line.getValue()) / 2;
        font.draw(g, line.getValue(), left + 1, y + 1, 0xFF000000);
        font.draw(g, line.getValue(), left, y, 0xFFFFFFFF);
    }
}
