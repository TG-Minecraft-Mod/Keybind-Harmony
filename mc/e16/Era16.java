package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Minecraft 1.16 to 1.19.4. */
public final class Era16 implements Era {
    @Override
    public HarmonySurface surface(Object graphics) {
        return new Surface16((PoseStack) graphics);
    }

    @Override
    public Object createSettings(Object parentScreen) {
        return new Settings16(parentScreen);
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
