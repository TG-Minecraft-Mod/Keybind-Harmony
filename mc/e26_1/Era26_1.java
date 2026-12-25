package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guardians.keybindharmony.HarmonySurface;
import dev.guardians.keybindharmony.mc.mixin.KeyPressMixin;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Minecraft 26.1. */
public final class Era26_1 implements Era {
    @Override
    public HarmonySurface surface(Object graphics) {
        return new Surface26((GuiGraphicsExtractor) graphics);
    }

    @Override
    public Object createSettings(Object parentScreen) {
        return new Settings26_1(parentScreen);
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
