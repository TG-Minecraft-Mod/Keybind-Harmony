package dev.guardians.keybindharmony.fabric;

import net.fabricmc.loader.api.LanguageAdapter;
import net.fabricmc.loader.api.LanguageAdapterException;
import net.fabricmc.loader.api.ModContainer;

/** Gives Mod Menu the right entry: before Minecraft 1.16.2 it had other class names. */
public final class ModMenuAdapter implements LanguageAdapter {
    @Override
    public <T> T create(ModContainer mod, String value, Class<T> type) throws LanguageAdapterException {
        try {
            boolean old = type.getName().startsWith("io.github.prospector.") || !exists("com.terraformersmc.modmenu.api.ModMenuApi");
            Object entry = Class.forName(value + (old ? "Old" : "")).getDeclaredConstructor().newInstance();
            return type.cast(entry);
        } catch (ReflectiveOperationException | ClassCastException e) {
            throw new LanguageAdapterException("Unknown Mod Menu version", e);
        }
    }

    private static boolean exists(String className) {
        return ModMenuAdapter.class.getClassLoader().getResource(className.replace('.', '/') + ".class") != null;
    }
}
