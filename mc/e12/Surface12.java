package dev.guardians.keybindharmony.mc12;

import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;

final class Surface12 implements HarmonySurface {
    /** In front of items and other mods' HUDs. */
    private static final float Z = 400f;
    private final ScaledResolution screen = new ScaledResolution(Minecraft.getMinecraft());
    private int depth;

    @Override
    public int width() {
        return screen.getScaledWidth();
    }

    @Override
    public int height() {
        return screen.getScaledHeight();
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argb) {
        Gui.drawRect(x1, y1, x2, y2, argb);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @Override
    public void text(String text, int x, int y, int argb) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(text, x, y, argb);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @Override
    public void push(float x, float y, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, depth++ == 0 ? Z : 0f);
        GlStateManager.scale(scale, scale, 1f);
    }

    @Override
    public void pop() {
        depth--;
        GlStateManager.popMatrix();
    }
}
