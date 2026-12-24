package ru.nursultan.port.ui;

import org.joml.Matrix3x2f;

final class Txt {
    private static float text(Matrix3x2f m, boolean icons, boolean bold, String s, float x, float y, float size, int c) {
        int px = Math.max(1, Math.round(size));
        var font = icons ? UiFont.icons(px) : bold ? UiFont.bold(px) : UiFont.regular(px);
        float k = size / px;
        Gfx.draw(new Matrix3x2f(m).translate(x, y).scale(k, k), () -> font.draw(Gfx.ctx, s, 0, 0, c));
        return font.width(s) * k;
    }
    static float reg(Matrix3x2f m, String s, float x, float y, float size, int c) { return text(m, false, false, s, x, y, size, c); }
    static float bold(Matrix3x2f m, String s, float x, float y, float size, int c) { return text(m, false, true, s, x, y, size, c); }
    static void icon(Matrix3x2f m, int cp, float x, float y, float size, int c) {
        text(m, cp != Icons.CHEVRON, true, Character.toString(cp), x, y, size, c);
    }
    static float wReg(String s, float size) { int px = Math.max(1, Math.round(size)); return UiFont.regular(px).width(s) * size / px; }
    static float wBold(String s, float size) { int px = Math.max(1, Math.round(size)); return UiFont.bold(px).width(s) * size / px; }
}
