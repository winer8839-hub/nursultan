package ru.nursultan.port.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;

final class Gfx {
    static GuiGraphics ctx;
    static ScreenRectangle scissor;
    /** Screen pixels per menu unit when the menu is at rest: textures are made at exactly this size. */
    static float res = 2;

    /** Moves the origin to a whole screen pixel so that edges and glyphs stay sharp. */
    static Matrix3x2f snap(Matrix3x2f m) {
        float gs = (float) Minecraft.getInstance().getWindow().getGuiScale();
        m.m20 = Math.round(m.m20 * gs) / gs;
        m.m21 = Math.round(m.m21 * gs) / gs;
        return m;
    }

    static void draw(Matrix3x2f m, Runnable body) {
        var pose = ctx.pose();
        pose.pushMatrix();
        var s = scissor;
        if (s != null) {
            pose.identity();
            ctx.enableScissor(s.left(), s.top(), s.right(), s.bottom());
        }
        pose.set(m);
        body.run();
        if (s != null) ctx.disableScissor();
        pose.popMatrix();
    }
}
