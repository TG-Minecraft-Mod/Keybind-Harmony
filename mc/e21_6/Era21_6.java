package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Minecraft 1.21.6 to 1.21.8. */
public final class Era21_6 implements Era {
    @Override
    public HarmonySurface surface(Object graphics) {
        return new Surface21_6((GuiGraphics) graphics);
    }

    @Override
    public Object createSettings(Object parentScreen) {
        return new Settings21_6(parentScreen);
    }

    @Override
    public String keyLabel(InputConstants.Key key, KeyMapping action) {
        return key.getDisplayName().getString();
    }

    @Override
    public boolean hasScreen(Minecraft mc) {
        return mc.screen != null;
    }

    @Override
    public void setScreen(Minecraft mc, Object screen) {
        mc.setScreen((Screen) screen);
    }

    @Override
    public void pressAnyKey(Minecraft mc, InputConstants.Key key) {
        mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), -1, 0, 1, 0);
    }
}
