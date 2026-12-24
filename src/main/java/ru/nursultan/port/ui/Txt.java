package ru.nursultan.port.ui;

import org.joml.Matrix3x2f;

final class Txt {
    // UiFont draws at half of the atlas size, so scale 2 / res maps one atlas pixel to one screen pixel.
    private static final float BOOST = 1.1f;
    private static int atlas(float size) { return Math.max(6, Math.round(size * BOOST * Gfx.res)); }

    private static void text(Matrix3x2f m, UiFont font, String s, float x, float y, int c) {
        var at = Gfx.snap(new Matrix3x2f(m).translate(x, y).scale(2 / Gfx.res));
        Gfx.draw(at, () -> font.draw(Gfx.ctx, s, 0, 0, Theme.color(c)));
    }
    private static float line(Matrix3x2f m, UiFont font, String s, float x, float y, float size, int c) {
        text(m, font, s, x, y - size * (BOOST - 1) * .58f, c);
        return font.width(s) * 2 / Gfx.res;
    }
    static float reg(Matrix3x2f m, String s, float x, float y, float size, int c) { return line(m, UiFont.medium(atlas(size)), s, x, y, size, c); }
    static float bold(Matrix3x2f m, String s, float x, float y, float size, int c) { return line(m, UiFont.bold(atlas(size)), s, x, y, size, c); }
    /** Icons are centred by their visible pixels inside a size x size box. */
    static void icon(Matrix3x2f m, int cp, float x, float y, float size, int c) {
        var font = cp == Icons.CHEVRON ? UiFont.bold(atlas(size)) : UiFont.icons(Math.max(6, Math.round(size * Gfx.res)));
        var ink = font.ink(cp);
        if (ink != null) {
            x += size / 2 - (float) ink.getCenterX() / Gfx.res;
            y += size / 2 - (float) ink.getCenterY() / Gfx.res;
        }
        text(m, font, Character.toString(cp), x, y, c);
    }
    static float wReg(String s, float size) { return UiFont.medium(atlas(size)).width(s) * 2 / Gfx.res; }
    static float wBold(String s, float size) { return UiFont.bold(atlas(size)).width(s) * 2 / Gfx.res; }
}
