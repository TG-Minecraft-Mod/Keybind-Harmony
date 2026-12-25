package dev.guardians.keybindharmony.mc.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Minecraft 1.21.9 to 26.1, where keyPress is private. */
@Mixin(KeyboardHandler.class)
public interface KeyPressMixin {
    @Invoker("keyPress")
    void keybindHarmony$keyPress(long window, int action, KeyEvent event);
}
