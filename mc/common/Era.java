package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** What differs between Minecraft versions. {@link GameVersion} picks one implementation. */
public interface Era {
    HarmonySurface surface(Object graphics);

    Object createSettings(Object parentScreen);

    boolean hasScreen(Minecraft mc);

    void setScreen(Minecraft mc, Object screen);

    String keyLabel(InputConstants.Key key, KeyMapping action);

    /** Sends a key press through the game's own key code, which then asks KeyMapping.matches (see {@link GlobalKeys}). */
    void pressAnyKey(Minecraft mc, InputConstants.Key key) throws ReflectiveOperationException;
}
