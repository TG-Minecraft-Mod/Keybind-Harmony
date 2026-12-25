package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Actions the game runs straight from the key press, before KeyMapping.set/click: fullscreen, screenshot, friends list.
 * They are found with KeyMapping.matches, so that is where they are held back, and later let through one at a time.
 */
public final class GlobalKeys {
    /** The one action allowed through while we run it ourselves. */
    private static KeyMapping running;

    private GlobalKeys() {}

    /** KeyMapping.matches. Returns the answer to give, or null to leave the game alone. */
    public static Boolean onMatches(KeyMapping action) {
        if (KeybindHarmony.platform() == null || !KeybindHarmony.isGlobal(action)) return null;
        if (running != null) return action == running;
        return KeybindHarmony.sharesKey(action) ? Boolean.FALSE : null;
    }

    static void run(Era era, KeyMapping action, InputConstants.Key key) {
        running = action;
        try {
            era.pressAnyKey(Minecraft.getInstance(), key);
        } catch (ReflectiveOperationException e) {
            KeybindHarmony.LOGGER.error("Could not run {}", action.getName(), e);
        } finally {
            running = null;
        }
    }
}
