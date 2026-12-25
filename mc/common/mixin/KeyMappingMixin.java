package dev.guardians.keybindharmony.mc.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guardians.keybindharmony.KeybindHarmony;
import dev.guardians.keybindharmony.mc.GlobalKeys;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void keybindHarmony$set(InputConstants.Key key, boolean down, CallbackInfo ci) {
        if (KeybindHarmony.onSet(key, down)) ci.cancel();
    }

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void keybindHarmony$click(InputConstants.Key key, CallbackInfo ci) {
        if (KeybindHarmony.onClick(key)) ci.cancel();
    }

    /**
     * matches(...) takes different arguments per version, and 26.2+ has two of them, so all are hooked without arguments.
     * Names: the game's own, Fabric's, Forge 1.17 to 1.20.4, Forge 1.15 and 1.16.
     */
    @Inject(method = {"matches*", "method_1417*", "m_90832_*", "func_197976_a*"}, at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void keybindHarmony$matches(CallbackInfoReturnable<Boolean> cir) {
        Boolean answer = GlobalKeys.onMatches((KeyMapping) (Object) this);
        if (answer != null) cir.setReturnValue(answer);
    }
}
