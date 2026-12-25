package dev.guardians.keybindharmony.mc.mixin;

import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void keybindHarmony$scroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (KeybindHarmony.onScroll(vertical)) ci.cancel();
    }
}
