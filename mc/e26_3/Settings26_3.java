package dev.guardians.keybindharmony.mc;

import dev.guardians.keybindharmony.HarmonyPanel;
import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Settings on Minecraft 26.3, which numbers keys and mouse buttons differently. */
final class Settings26_3 extends Screen {
    private final HarmonyPanel panel;

    Settings26_3(Object parent) {
        super(Component.nullToEmpty("Keybind Harmony"));
        panel = new HarmonyPanel(parent);
    }

    @Override
    protected void init() {
        panel.resize(width, height);
    }

    /** Without the blur of newer versions: the list is placed on the picture behind this screen. */
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (KeybindHarmony.platform().inWorld()) {
            g.fill(0, 0, width, height, 0x90101010);
        } else {
            super.extractBackground(g, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        panel.render(new Surface26(g), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return panel.mouseClicked(event.x(), event.y(), event.button() == 1 ? 0 : event.button() == 3 ? 1 : 2);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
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
