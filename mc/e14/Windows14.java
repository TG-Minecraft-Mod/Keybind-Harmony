package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Field;

/** The game window: a public field in 1.14.4, a private one with a getter in 1.15. */
final class Windows14 {
    private static Window window;

    private Windows14() {}

    static Window of(Minecraft mc) {
        if (window != null) return window;
        for (Field f : Minecraft.class.getDeclaredFields()) {
            if (f.getType() != Window.class) continue;
            try {
                f.setAccessible(true);
                return window = (Window) f.get(mc);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("Game window not found");
    }
}
