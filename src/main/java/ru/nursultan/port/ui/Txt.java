package ru.nursultan.port.ui;

import org.joml.Matrix3x2f;

final class Txt {
    // UiFont draws at half of the atlas size, so the atlas is twice the wanted size.
    private static final float BOOST = 1.1f;
    private static int atlas(float size) { return Math.max(2, Math.round(size * BOOST * 2)); }
    private static float fit(float size) { return size * BOOST * 2 / atlas(size); }

    private static float text(Matrix3x2f m, boolean icons, boolean bold, String s, float x, float y, float size, int c) {
        var font = icons ? UiFont.icons(atlas(size)) : bold ? UiFont.bold(atlas(size)) : UiFont.regular(atlas(size));
        float k = fit(size);
        float top = y - size * (BOOST - 1) * .58f;
        Gfx.draw(new Matrix3x2f(m).translate(x, top).scale(k, k), () -> font.draw(Gfx.ctx, s, 0, 0, Theme.color(c)));
        return font.width(s) * k;
    }
    static float reg(Matrix3x2f m, String s, float x, float y, float size, int c) { return text(m, false, false, s, x, y, size, c); }
    static float bold(Matrix3x2f m, String s, float x, float y, float size, int c) { return text(m, false, true, s, x, y, size, c); }
    static void icon(Matrix3x2f m, int cp, float x, float y, float size, int c) {
        text(m, cp != Icons.CHEVRON, true, Character.toString(cp), x, y, size, c);
    }
    static float wReg(String s, float size) { return UiFont.regular(atlas(size)).width(s) * fit(size); }
    static float wBold(String s, float size) { return UiFont.bold(atlas(size)).width(s) * fit(size); }
}
