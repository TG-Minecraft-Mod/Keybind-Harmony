package dev.guardians.keybindharmony.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.guardians.keybindharmony.KeybindHarmonyApi;
import net.minecraft.client.gui.screens.Screen;

public final class ModMenuEntry implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> (Screen) KeybindHarmonyApi.createSettingsScreen(parent);
    }
}
