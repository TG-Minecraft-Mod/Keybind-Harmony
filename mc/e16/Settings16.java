package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.guardians.keybindharmony.HarmonyPanel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings on Minecraft 1.16 to 1.19.4. */
final class Settings16 extends Screen {
    private final HarmonyPanel panel;

    Settings16(Object parent) {
        super(Component.nullToEmpty("Keybind Harmony"));
        panel = new HarmonyPanel(parent);
    }

    @Override
    protected void init() {
        panel.resize(width, height);
    }

    @Override
    public void render(PoseStack g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        panel.render(new Surface16(g), mouseX, mouseY);
    }

    /** Forge's name for render on 1.19.3 and 1.19.4. */
    public void m_86412_(PoseStack g, int mouseX, int mouseY, float partialTick) {
        render(g, mouseX, mouseY, partialTick);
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
