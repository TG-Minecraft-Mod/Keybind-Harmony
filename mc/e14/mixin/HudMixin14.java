package dev.guardians.keybindharmony.mc.mixin;

import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;

/** Minecraft 1.14.4 to 1.15.2. Placed after the HUD call, because Forge puts its own class there. */
@Mixin(GameRenderer.class)
public abstract class HudMixin14 {
    @Inject(method = "render(FJZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(F)V", shift = At.Shift.AFTER))
    private void keybindHarmony$hud(float partialTick, long nanos, boolean tick, CallbackInfo ci) {
        KeybindHarmony.onHud(null);
    }
}
