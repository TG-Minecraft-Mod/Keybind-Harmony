package dev.guardians.keybindharmony.mc;

import dev.guardians.keybindharmony.HarmonyPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings on Minecraft 1.21.6 to 1.21.8. */
final class Settings21_6 extends Screen {
    private final HarmonyPanel panel;

    Settings21_6(Object parent) {
        super(Component.nullToEmpty("Keybind Harmony"));
        panel = new HarmonyPanel(parent);
    }

    @Override
    protected void init() {
        panel.resize(width, height);
    }

    /** HarmonyPanel draws its own full-screen backdrop without blur. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        panel.render(new Surface21_6(g), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return panel.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return panel.mouseDragged(x, y);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return panel.mouseReleased();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return panel.mouseScrolled(x, y, vertical);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return panel.keyPressed(Keys.panelKey(key), hasShiftDown()) || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() {
        panel.onClosed();
    }
}
