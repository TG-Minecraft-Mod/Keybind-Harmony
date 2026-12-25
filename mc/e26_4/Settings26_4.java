package dev.guardians.keybindharmony.mc;

import dev.guardians.keybindharmony.HarmonyPanel;
import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Settings on Minecraft 26.4, where drawing no longer gets the mouse position. */
final class Settings26_4 extends Screen {
    private final HarmonyPanel panel;
    private double mouseX = -1;
    private double mouseY = -1;

    Settings26_4(Object parent) {
        super(Component.nullToEmpty("Keybind Harmony"));
        panel = new HarmonyPanel(parent);
    }

    @Override
    protected void init() {
        panel.resize(width, height);
    }

    /** Without the blur of newer versions: the list is placed on the picture behind this screen. */
    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        if (KeybindHarmony.platform().inWorld()) {
            g.fill(0, 0, width, height, 0x90101010);
        } else {
            super.extractBackground(g);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        panel.render(new Surface26(g), mouseX, mouseY);
    }

    @Override
    public void mouseMoved(double x, double y) {
        mouseX = x;
        mouseY = y;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return panel.mouseClicked(event.x(), event.y(), event.button() == 1 ? 0 : event.button() == 3 ? 1 : 2);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        mouseMoved(event.x(), event.y());
        return panel.mouseDragged(event.x(), event.y());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return panel.mouseReleased();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return panel.mouseScrolled(x, y, vertical);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return panel.keyPressed(Keys.panelKey(event.key()), event.hasShiftDown()) || super.keyPressed(event);
    }

    @Override
    public void removed() {
        panel.onClosed();
    }
}
