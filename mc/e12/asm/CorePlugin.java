package dev.guardians.keybindharmony.mc12.asm;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import java.util.Map;

/** Minecraft 1.12.2 has no mixins, so the three key hooks are put in here. */
@IFMLLoadingPlugin.Name("Keybind Harmony")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1001) // after Forge has renamed the game
@IFMLLoadingPlugin.TransformerExclusions("dev.guardians.keybindharmony.mc12.asm.")
public final class CorePlugin implements IFMLLoadingPlugin {
    @Override
    public String[] getASMTransformerClass() {
        return new String[]{"dev.guardians.keybindharmony.mc12.asm.KeyBindingPatch"};
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {}

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
