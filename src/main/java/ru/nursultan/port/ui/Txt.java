package ru.nursultan.port.ui;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

final class Txt {
    // UiFont draws at half of the atlas size, so scale 2 / res maps one atlas pixel to one screen pixel.
    private static final float BOOST = 1.1f;
    private static int atlas(float size) { return Math.max(6, Math.round(size * BOOST * Gfx.res)); }

    private record Key(String text, boolean bold, int px) {}
    private record Line(Identifier id, int w, int h, float advance) {}
    private static final LinkedHashMap<Key, Line> cache = new LinkedHashMap<>(256, .75f, true);
    private static final List<Identifier> dead = new ArrayList<>();
    private static final Map<Boolean, Font> fonts = new HashMap<>();
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static int ids;

    /** Call once per frame before drawing: frees textures evicted during the previous frame. */
    static void flush() {
        dead.forEach(Minecraft.getInstance().getTextureManager()::release);
        dead.clear();
    }

    private static Font font(boolean bold, int px) {
        return fonts.computeIfAbsent(bold, b -> {
            try (var in = Txt.class.getResourceAsStream("/assets/nursultan/fonts/" + (b ? "sf_bold" : "sf_medium") + ".ttf")) {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            } catch (Exception e) { throw new IllegalStateException(e); }
        }).deriveFont((float) px);
    }

    /** The whole string is rendered at once, so letter spacing and baseline stay even. */
    private static Line build(Key key) {
        Font f = font(key.bold, key.px);
        float advance = (float) f.getStringBounds(key.text, FRC).getWidth();
        var metrics = f.getLineMetrics("Ay", FRC);
        int w = (int) Math.ceil(advance) + 4, h = (int) Math.ceil(metrics.getAscent() + metrics.getDescent()) + 2;
        var canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        var g = canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setFont(f);
        g.setColor(java.awt.Color.WHITE);
        g.drawString(key.text, 2, metrics.getAscent() + 1);
        g.dispose();
        var image = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) image.setPixel(x, y, canvas.getRGB(x, y));
        var id = Identifier.fromNamespaceAndPath("nursultan", "ui/text_" + ids++);
        Minecraft.getInstance().getTextureManager().register(id, new UiTexture(id.toString(), image));
        return new Line(id, w, h, advance);
    }

    private static float line(Matrix3x2f m, boolean bold, String s, float x, float y, float size, int c) {
        if (s.isEmpty()) return 0;
        var key = new Key(s, bold, atlas(size));
        Line line = cache.get(key);
        if (line == null) {
            line = build(key);
            cache.put(key, line);
            if (cache.size() > 500) {
                var oldest = cache.values().iterator();
                dead.add(oldest.next().id);
                oldest.remove();
            }
        }
        var l = line;
        int color = Theme.color(c);
        var at = Gfx.snap(new Matrix3x2f(m).translate(x - 2 / Gfx.res, y - size * (BOOST - 1) * .58f).scale(1 / Gfx.res));
        Gfx.draw(at, () -> Gfx.ctx.blit(RenderPipelines.GUI_TEXTURED, l.id, 0, 0, 0, 0, l.w, l.h, l.w, l.h, l.w, l.h, color));
        return l.advance / Gfx.res;
    }
    static float reg(Matrix3x2f m, String s, float x, float y, float size, int c) { return line(m, false, s, x, y, size, c); }
    static float bold(Matrix3x2f m, String s, float x, float y, float size, int c) { return line(m, true, s, x, y, size, c); }
    /** Icons are centred by their visible pixels inside a size x size box. */
    static void icon(Matrix3x2f m, int cp, float x, float y, float size, int c) {
        var font = cp == Icons.CHEVRON ? UiFont.bold(atlas(size)) : UiFont.icons(Math.max(6, Math.round(size * Gfx.res)));
        var ink = font.ink(cp);
        if (ink != null) {
            x += size / 2 - (float) ink.getCenterX() / Gfx.res;
            y += size / 2 - (float) ink.getCenterY() / Gfx.res;
        }
        var at = Gfx.snap(new Matrix3x2f(m).translate(x, y).scale(2 / Gfx.res));
        Gfx.draw(at, () -> font.draw(Gfx.ctx, Character.toString(cp), 0, 0, Theme.color(c)));
    }
    static float wReg(String s, float size) { return (float) font(false, atlas(size)).getStringBounds(s, FRC).getWidth() / Gfx.res; }
    static float wBold(String s, float size) { return (float) font(true, atlas(size)).getStringBounds(s, FRC).getWidth() / Gfx.res; }
}
