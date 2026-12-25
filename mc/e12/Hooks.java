package dev.guardians.keybindharmony.mc12;

import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.settings.KeyBinding;

/** Called from the patched KeyBinding class. */
public final class Hooks {
    private Hooks() {}

    public static boolean onSet(int code, boolean down) {
        return code != 0 && KeybindHarmony.onSet(code, down);
    }

    public static boolean onClick(int code) {
        return code != 0 && KeybindHarmony.onClick(code);
    }

    /** Fullscreen and screenshot run straight from the key press; while they share a key they wait in the list. */
    public static boolean holdBack(Object action) {
        return KeybindHarmony.platform() != null && KeybindHarmony.isGlobal(action) && KeybindHarmony.sharesKey((KeyBinding) action);
    }
}
