package ru.nursultan.port.ui;

import org.joml.Matrix3x2f;

final class SdfRect {
    static void fill(Matrix3x2f m, float x, float y, float w, float h, float r, int c) {
        Gfx.draw(m, () -> UiShapes.box(Gfx.ctx, x, y, w, h, r, c, 0));
    }
    static void border(Matrix3x2f m, float x, float y, float w, float h, float r, float t, int c) {
        Gfx.draw(m, () -> UiShapes.box(Gfx.ctx, x, y, w, h, r, 0, c));
    }
    static void gradient(Matrix3x2f m, float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
        Gfx.draw(m, () -> UiShapes.roundedGradient(Gfx.ctx, x, y, w, h, r, tl, tr, br, bl, 1f));
    }
    static void flow(Matrix3x2f m, float x, float y, float w, float h, float r) { flow(m, x, y, w, h, r, 1f); }
    static void flow(Matrix3x2f m, float x, float y, float w, float h, float r, float alpha) {
        fill(m, x, y, w, h, r, fade(alpha));
    }
    static void flowGlow(Matrix3x2f m, float x, float y, float w, float h, float r, float spread, float alpha) {
        fill(m, x - spread / 2, y - spread / 2, w + spread, h + spread, r + spread / 2, fade(alpha * .25f));
    }
    private static int fade(float alpha) {
        return (Math.clamp(Math.round(alpha * 255), 0, 255) << 24) | (UiShapes.ACCENT & 0xFFFFFF);
    }
}
