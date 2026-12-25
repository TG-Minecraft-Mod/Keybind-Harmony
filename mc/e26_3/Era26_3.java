package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Minecraft 26.3. */
public final class Era26_3 implements Era {
    @Override
    public HarmonySurface surface(Object graphics) {
        return new Surface26((GuiGraphicsExtractor) graphics);
    }

    @Override
    public Object createSettings(Object parentScreen) {
        return new Settings26_3(parentScreen);
    }

    @Override
    public String keyLabel(InputConstants.Key key, KeyMapping action) {
        return key.getDisplayName().getString();
    }

    @Override
    public boolean hasScreen(Minecraft mc) {
        return mc.gui.screen() != null;
    }

    @Override
    public void setScreen(Minecraft mc, Object screen) {
        mc.gui.setScreen((Screen) screen);
    }

    @Override
    public void pressAnyKey(Minecraft mc, InputConstants.Key key) {
        mc.handleGlobalKeyPress(key, false);
    }
}
