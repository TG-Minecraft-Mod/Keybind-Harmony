package dev.guardians.keybindharmony.fabric;

import dev.guardians.keybindharmony.mc.McPlatform;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class KeybindHarmonyFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        McPlatform.init();
        if (FabricLoader.getInstance().isModLoaded("oneconfig")) addToOneConfig();
    }

    /** By name, because OneConfig is optional and the class is only in the jar for Minecraft 26.1 and newer. */
    private static void addToOneConfig() {
        try {
            Class.forName("dev.guardians.keybindharmony.fabric.OneConfigHud").getDeclaredMethod("register").invoke(null);
        } catch (ClassNotFoundException e) {
            // Older Minecraft: the settings screen is all there is.
        } catch (ReflectiveOperationException | LinkageError e) {
            System.err.println("[Keybind Harmony] This OneConfig version has another HUD editor; the list keeps its own place. " + e);
        }
    }
}