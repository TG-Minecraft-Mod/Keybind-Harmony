package dev.guardians.keybindharmony.mc;

import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import org.lwjgl.opengl.GL11;

final class Surface14 implements HarmonySurface {
    /** In front of items and other mods' HUDs. */
    private static final float Z = 400f;
    private int depth;

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    @Override
    public int width() {
        return Windows14.of(mc()).getGuiScaledWidth();
    }

    @Override
    public int height() {
        return Windows14.of(mc()).getGuiScaledHeight();
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argb) {
        GuiComponent.fill(x1, y1, x2, y2, argb);
    }

    @Override
    public void text(String text, int x, int y, int argb) {
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        if (!blend) GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        mc().font.drawShadow(text, x, y, argb);
        if (!blend) GL11.glDisable(GL11.GL_BLEND);
    }

    @Override
    public void push(float x, float y, float scale) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, depth++ == 0 ? Z : 0f);
        GL11.glScalef(scale, scale, 1f);
    }

    @Override
    public void pop() {
        depth--;
        GL11.glPopMatrix();
    }
}
