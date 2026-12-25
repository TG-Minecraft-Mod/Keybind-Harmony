package dev.guardians.keybindharmony.mc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.guardians.keybindharmony.KeybindHarmony;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Minecraft 1.16 to 1.19.4. Placed after the HUD call, because Forge puts its own class there. */
@Mixin(GameRenderer.class)
public abstract class HudMixin16 {
    @Unique
    private static PoseStack keybindHarmony$graphics;

    @ModifyArg(method = "render(FJZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(Lcom/mojang/blaze3d/vertex/PoseStack;F)V"), index = 0)
    private PoseStack keybindHarmony$remember(PoseStack graphics) {
        keybindHarmony$graphics = graphics;
        return graphics;
    }

    @Inject(method = "render(FJZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(Lcom/mojang/blaze3d/vertex/PoseStack;F)V", shift = At.Shift.AFTER))
    private void keybindHarmony$hud(float partialTick, long nanos, boolean tick, CallbackInfo ci) {
        KeybindHarmony.onHud(keybindHarmony$graphics);
        keybindHarmony$graphics = null;
    }
}
