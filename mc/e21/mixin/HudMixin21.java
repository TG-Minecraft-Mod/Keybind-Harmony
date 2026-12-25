package dev.guardians.keybindharmony.mc.mixin;

import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;

/** Minecraft 1.21 to 1.21.11. */
@Mixin(Gui.class)
public abstract class HudMixin21 {
    // RETURN, not TAIL: Forge 1.21.11 and later draws its layers and returns early.
    @Inject(method = "render", at = @At("RETURN"))
    private void keybindHarmony$hud(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        KeybindHarmony.onHud(graphics);
    }
}
