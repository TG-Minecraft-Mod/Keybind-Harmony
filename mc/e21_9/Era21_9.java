package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guardians.keybindharmony.HarmonySurface;
import dev.guardians.keybindharmony.mc.mixin.KeyPressMixin;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Minecraft 1.21.9 to 1.21.11. */
public final class Era21_9 implements Era {
    @Override
    public HarmonySurface surface(Object graphics) {
        return new Surface21_9((GuiGraphics) graphics);
    }

    @Override
    public Object createSettings(Object parentScreen) {
        return new Settings21_9(parentScreen);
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
        ((KeyPressMixin) mc.keyboardHandler).keybindHarmony$keyPress(mc.getWindow().handle(), 1, new KeyEvent(-1, 0, 0));
    }
}
