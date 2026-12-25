package dev.guardians.keybindharmony.fabric;

import dev.guardians.keybindharmony.KeybindHarmony;
import dev.guardians.keybindharmony.KeybindHarmonyApi;
import io.github.prospector.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Function;

/** Mod Menu for Minecraft 1.14.4 to 1.16.1. */
public final class ModMenuEntryOld implements ModMenuApi {
    @Override
    public String getModId() {
        return KeybindHarmony.MOD_ID;
    }

    @Override
    public Function<Screen, ? extends Screen> getConfigScreenFactory() {
        return parent -> (Screen) KeybindHarmonyApi.createSettingsScreen(parent);
    }
}
