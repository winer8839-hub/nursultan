package ru.nursultan.port.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Util;

/** Animated EzraDLC logo: soft breathing glow plus a bright shimmer that sweeps across it. */
public final class LogoArt {
    private static final String ICON = "icons/mainmenu/icon.png";
    private static final String GLOW = "icons/mainmenu/outline.png";

    private LogoArt() {
    }

    private static int argb(int alpha, int rgb) {
        return (Math.clamp(alpha, 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    public static void draw(GuiGraphics g, float x, float y, float w, float h, int alpha, boolean glow) {
        try {
            long ms = Util.getMillis();
            if (glow) {
                float breathe = 0.5f + 0.5f * (float) Math.sin(ms / 700.0);
                float gw = w * 1.9f;
                float gh = gw * 1415.0f / 1945.0f;
                UiShapes.texturedRect(g, UiShapes.linearIcon(GLOW), x + w / 2.0f - gw / 2.0f, y + h / 2.0f - gh / 2.0f,
                    gw, gh, argb(Math.round(alpha * (0.22f + 0.30f * breathe)), 0xFFFFFF));
            }
            var icon = UiShapes.linearIcon(ICON);
            UiShapes.texturedRect(g, icon, x, y, w, h, argb(alpha, 0xC4C4C4));
            float cycle = (ms % 3600L) / 3600.0f;
            float start = -0.3f + cycle * 1.6f;
            strip(g, icon, x, y, w, h, start, 0.26f, Math.round(alpha * 0.45f));
            strip(g, icon, x, y, w, h, start + 0.06f, 0.14f, alpha);
        } catch (RuntimeException ignored) {
            // a missing texture must never break a screen
        }
    }

    private static void strip(GuiGraphics g, net.minecraft.resources.Identifier icon, float x, float y, float w, float h,
                              float from, float width, int alpha) {
        float a = Math.clamp(from, 0.0f, 1.0f);
        float b = Math.clamp(from + width, 0.0f, 1.0f);
        if (b - a <= 0.002f || alpha <= 0) {
            return;
        }
        UiShapes.roundedImage(g, icon, x + a * w, y, (b - a) * w, h, 0.0f, a, 0.0f, b - a, 1.0f, argb(alpha, 0xFFFFFF));
    }
}
