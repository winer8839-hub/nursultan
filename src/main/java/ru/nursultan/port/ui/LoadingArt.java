package ru.nursultan.port.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Util;

/** Black-and-white EzraDLC loading screen drawn over Minecraft's own loading overlay. */
public final class LoadingArt {
    private static long startedAt;

    private LoadingArt() {
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    public static void render(GuiGraphics g) {
        long now = Util.getMillis();
        if (startedAt == 0L) {
            startedAt = now;
        }
        float elapsed = (now - startedAt) / 1000.0f;
        int w = g.guiWidth();
        int h = g.guiHeight();
        g.fill(0, 0, w, h, 0xFF000000);

        float t = (now % 600000L) / 1000.0f;
        int glow = Math.round(30.0f + 10.0f * (float) Math.sin(t * 0.8f));
        int gc = (glow << 24) | 0xFFFFFF;
        UiShapes.gradient(g, w * 0.2f, 0, w * 0.3f, h, 0x00FFFFFF, gc, gc, 0x00FFFFFF);
        UiShapes.gradient(g, w * 0.5f, 0, w * 0.3f, h, gc, 0x00FFFFFF, 0x00FFFFFF, gc);

        for (int i = 0; i < 40; i++) {
            float sx = frac((float) Math.sin(i * 12.9898) * 43758.5453f);
            float sy = frac((float) Math.sin(i * 78.233) * 24634.6345f);
            float sp = 4.0f + frac((float) Math.sin(i * 39.346) * 31415.9265f) * 12.0f;
            float y = h + 4.0f - ((t * sp + sy * (h + 8.0f)) % (h + 8.0f));
            float fade = Math.clamp(Math.min(y, h - y) / (h * 0.2f), 0.0f, 1.0f);
            float tw = 0.55f + 0.45f * (float) Math.sin(t * 1.5f + i * 1.7f);
            int a = Math.round(fade * tw * 90.0f);
            int px = Math.round(sx * w + (float) Math.sin(t * 0.4f + i) * 5.0f);
            int py = Math.round(y);
            g.fill(px, py, px + 1, py + 1, (a << 24) | 0xFFFFFF);
        }

        float lw = Math.min(w * 0.42f, 230.0f);
        float lh = lw * 781.0f / 983.0f;
        float lx = w / 2.0f - lw / 2.0f;
        float ly = h / 2.0f - lh / 2.0f - 8.0f;
        LogoArt.draw(g, lx, ly, lw, lh, 255, true);

        float bw = lw * 0.8f;
        int bx = Math.round(w / 2.0f - bw / 2.0f);
        int by = Math.round(ly + lh + 14.0f);
        float progress = 0.96f * (1.0f - (float) Math.exp(-elapsed / 3.2f));
        g.fill(bx, by, bx + Math.round(bw), by + 2, 0x33FFFFFF);
        g.fill(bx, by, bx + Math.round(bw * progress), by + 2, 0xFFFFFFFF);
    }
}
