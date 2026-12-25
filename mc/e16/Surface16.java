package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;

final class Surface16 implements HarmonySurface {
    /** In front of items and other mods' HUDs. */
    private static final double Z = 400;
    private final PoseStack pose;
    private int depth;

    Surface16(PoseStack pose) {
        this.pose = pose;
    }

    @Override
    public int width() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    @Override
    public int height() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argb) {
        GuiComponent.fill(pose, x1, y1, x2, y2, argb);
    }

    @Override
    public void text(String text, int x, int y, int argb) {
        Minecraft.getInstance().font.drawShadow(pose, text, x, y, argb);
    }

    @Override
    public void push(float x, float y, float scale) {
        pose.pushPose();
        pose.translate((double) x, (double) y, depth++ == 0 ? Z : 0);
        pose.scale(scale, scale, 1f);
    }

    @Override
    public void pop() {
        depth--;
        pose.popPose();
    }
}
