package dev.guardians.keybindharmony.mc;

import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class Surface20 implements HarmonySurface {
    /** In front of items and other mods' HUDs. */
    private static final double Z = 400;
    private int depth;
    private final GuiGraphics g;

    Surface20(GuiGraphics g) {
        this.g = g;
    }

    @Override
    public int width() {
        return g.guiWidth();
    }

    @Override
    public int height() {
        return g.guiHeight();
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argb) {
        g.fill(x1, y1, x2, y2, argb);
    }

    @Override
    public void text(String text, int x, int y, int argb) {
        g.drawString(Minecraft.getInstance().font, text, x, y, argb, true);
    }

    @Override
    public void push(float x, float y, float scale) {
        g.pose().pushPose();
        g.pose().translate((double) x, (double) y, depth++ == 0 ? Z : 0);
        g.pose().scale(scale, scale, 1f);
    }

    @Override
    public void pop() {
        depth--;
        g.pose().popPose();
    }
}
