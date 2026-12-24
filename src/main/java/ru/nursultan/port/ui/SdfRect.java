package ru.nursultan.port.ui;

import org.joml.Matrix3x2f;

final class SdfRect {
    static void fill(Matrix3x2f m, float x, float y, float w, float h, float r, int c) {
        box(m, x, y, w, h, r, Theme.color(c), 0);
    }
    static void border(Matrix3x2f m, float x, float y, float w, float h, float r, float t, int c) {
        box(m, x, y, w, h, r, 0, Theme.color(c));
    }
    static void gradient(Matrix3x2f m, float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
        Gfx.draw(m, () -> UiShapes.roundedGradient(Gfx.ctx, x, y, w, h, r, Theme.color(tl), Theme.color(tr), Theme.color(br), Theme.color(bl), 1f));
    }
    static void flow(Matrix3x2f m, float x, float y, float w, float h, float r) { flow(m, x, y, w, h, r, 1f); }
    static void flow(Matrix3x2f m, float x, float y, float w, float h, float r, float alpha) {
        box(m, x, y, w, h, r, fade(alpha), 0);
    }
    static void flowGlow(Matrix3x2f m, float x, float y, float w, float h, float r, float spread, float alpha) {
        box(m, x - spread / 2, y - spread / 2, w + spread, h + spread, r + spread / 2, fade(alpha * .25f), 0);
    }
    private static void box(Matrix3x2f m, float x, float y, float w, float h, float r, int fill, int stroke) {
        float res = Gfx.res;
        int pw = Math.max(1, Math.round(w * res)), ph = Math.max(1, Math.round(h * res));
        var at = Gfx.snap(new Matrix3x2f(m).translate(x, y).scale(1 / res));
        Gfx.draw(at, () -> UiShapes.crisp(Gfx.ctx, pw, ph, r * res / 2, fill, stroke));
    }
    private static int fade(float alpha) {
        return (Math.clamp(Math.round(alpha * 255), 0, 255) << 24) | Theme.accent();
    }
}
