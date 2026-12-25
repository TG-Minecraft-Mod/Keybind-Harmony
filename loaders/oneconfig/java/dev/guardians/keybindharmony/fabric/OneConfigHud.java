package dev.guardians.keybindharmony.fabric;

import dev.guardians.keybindharmony.KeybindHarmonyApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.polyfrost.oneconfig.api.hud.v1.Hud;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;
import org.polyfrost.oneconfig.api.hud.v1.LegacyHud;

/**
 * The list as an element of OneConfig's HUD editor (Minecraft 26.1 and newer). Once the player adds it there, OneConfig
 * decides where it is and how big; until then Keybind Harmony's own place and size count. Only loaded with OneConfig.
 */
public final class OneConfigHud extends LegacyHud {
    private OneConfigHud() {
        super("keybind_harmony", "Keybind Harmony", Hud.Category.getINFO());
    }

    static void register() {
        HudManager.register(new OneConfigHud());
        KeybindHarmonyApi.setExternalRenderer(OneConfigHud::added);
    }

    private static boolean added() {
        for (Hud hud : HudManager.instances()) {
            if (hud instanceof OneConfigHud) return true;
        }
        return false;
    }

    /** OneConfig may ask for the size before the game has loaded its font. */
    private static boolean canMeasure() {
        return KeybindHarmonyApi.isReady() && Minecraft.getInstance() != null && Minecraft.getInstance().font != null;
    }

    @Override
    public float getWidth() {
        return canMeasure() ? KeybindHarmonyApi.width() : 100;
    }

    @Override
    public float getHeight() {
        return canMeasure() ? KeybindHarmonyApi.height() : 60;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics) {
        KeybindHarmonyApi.render(graphics, 0, 0, 1, HudManager.isPreviewing(this));
    }

    @Override
    public boolean shouldShow() {
        return KeybindHarmonyApi.isOpen();
    }

    @Override
    public boolean update() {
        return false;
    }

    @Override
    public boolean multipleInstancesAllowed() {
        return false;
    }

    // The list draws its own background; its colour and opacity are in Keybind Harmony's settings.
    @Override
    public boolean hasBackground() {
        return false;
    }

    @Override
    public boolean hasBorder() {
        return false;
    }
}