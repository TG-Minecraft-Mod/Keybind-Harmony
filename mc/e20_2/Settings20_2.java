package dev.guardians.keybindharmony.mc;

import dev.guardians.keybindharmony.HarmonyPanel;
import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings on Minecraft 1.20.2 to 1.21.5. */
final class Settings20_2 extends Screen {
    private final HarmonyPanel panel;

    Settings20_2(Object parent) {
        super(Component.nullToEmpty("Keybind Harmony"));
        panel = new HarmonyPanel(parent);
    }

    @Override
    protected void init() {
        panel.resize(width, height);
    }

    /** Without the blur of newer versions: the list is placed on the picture behind this screen. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (KeybindHarmony.platform().inWorld()) {
            g.fill(0, 0, width, height, 0x90101010);
        } else {
            super.renderBackground(g, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        panel.render(new Surface20(g), mouseX, mouseY);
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
