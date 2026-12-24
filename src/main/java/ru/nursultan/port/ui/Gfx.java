package ru.nursultan.port.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;

final class Gfx {
    static GuiGraphics ctx;
    static ScreenRectangle scissor;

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
