package dev.guardians.keybindharmony.mc.mixin;

import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Minecraft 1.20 to 1.20.6. Placed after the HUD call, because Forge puts its own class there. */
@Mixin(GameRenderer.class)
public abstract class HudMixin20 {
    @Unique
    private static GuiGraphics keybindHarmony$graphics;

    @ModifyArg(method = "render(FJZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;F)V"), index = 0)
    private GuiGraphics keybindHarmony$remember(GuiGraphics graphics) {
        keybindHarmony$graphics = graphics;
        return graphics;
    }

    @Inject(method = "render(FJZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;F)V", shift = At.Shift.AFTER))
    private void keybindHarmony$hud(float partialTick, long nanos, boolean tick, CallbackInfo ci) {
        KeybindHarmony.onHud(keybindHarmony$graphics);
        keybindHarmony$graphics = null;
    }
}
