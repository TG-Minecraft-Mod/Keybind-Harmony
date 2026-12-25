package dev.guardians.keybindharmony.mc;

import dev.guardians.keybindharmony.HarmonyPanel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;

/** Settings on Minecraft 1.14.4 to 1.15.2. */
final class Settings14 extends Screen {
    private final HarmonyPanel panel;

    Settings14(Object parent) {
        super(new TextComponent("Keybind Harmony"));
        panel = new HarmonyPanel(parent);
    }

    @Override
    protected void init() {
        panel.resize(width, height);
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        panel.render(new Surface14(), mouseX, mouseY);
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
    public boolean mouseScrolled(double x, double y, double amount) {
        return panel.mouseScrolled(x, y, amount);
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
