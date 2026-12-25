package dev.guardians.keybindharmony.mc12;

import dev.guardians.keybindharmony.HarmonyPanel;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

final class Settings12 extends GuiScreen {
    private final HarmonyPanel panel;

    Settings12(Object parent) {
        panel = new HarmonyPanel(parent);
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        panel.resize(width, height);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        panel.render(new Surface12(), mouseX, mouseY);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        panel.mouseClicked(x, y, button);
    }

    @Override
    protected void mouseClickMove(int x, int y, int button, long heldMillis) {
        panel.mouseDragged(x, y);
    }

    @Override
    protected void mouseReleased(int x, int y, int button) {
        panel.mouseReleased();
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        double x = (double) Mouse.getEventX() * width / mc.displayWidth;
        double y = height - (double) Mouse.getEventY() * height / mc.displayHeight - 1;
        panel.mouseScrolled(x, y, wheel > 0 ? 1 : -1);
    }

    @Override
    protected void keyTyped(char typed, int key) {
        panel.keyPressed(panelKey(key), isShiftKeyDown());
    }

    private static int panelKey(int key) {
        switch (key) {
            case Keyboard.KEY_ESCAPE: return HarmonyPanel.KEY_ESCAPE;
            case Keyboard.KEY_TAB: return HarmonyPanel.KEY_TAB;
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_NUMPADENTER: return HarmonyPanel.KEY_ENTER;
            case Keyboard.KEY_SPACE: return HarmonyPanel.KEY_SPACE;
            case Keyboard.KEY_UP: return HarmonyPanel.KEY_UP;
            case Keyboard.KEY_DOWN: return HarmonyPanel.KEY_DOWN;
            case Keyboard.KEY_LEFT: return HarmonyPanel.KEY_LEFT;
            case Keyboard.KEY_RIGHT: return HarmonyPanel.KEY_RIGHT;
            default: return HarmonyPanel.KEY_OTHER;
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        panel.onClosed();
    }
}
