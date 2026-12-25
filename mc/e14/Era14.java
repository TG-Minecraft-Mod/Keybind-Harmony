package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Minecraft 1.14.4 to 1.15.2. */
public final class Era14 implements Era {
    @Override
    public HarmonySurface surface(Object graphics) {
        return new Surface14();
    }

    @Override
    public Object createSettings(Object parentScreen) {
        return new Settings14(parentScreen);
    }

    @Override
    public String keyLabel(InputConstants.Key key, KeyMapping action) {
        return action.getTranslatedKeyMessage();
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
        mc.keyboardHandler.keyPress(Windows14.of(mc).getWindow(), -1, 0, 1, 0);
    }
}
