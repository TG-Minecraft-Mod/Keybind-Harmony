package dev.guardians.keybindharmony;

import java.util.function.BooleanSupplier;

/**
 * For clients and mods that want Keybind Harmony inside their own settings or HUD editor.
 * Everything here keeps its name and meaning between versions. Call it on the game thread, after the game has started.
 *
 * <p>To draw the list yourself: call {@link #setExternalRenderer} once, then {@link #render} from your HUD every frame.
 * To only offer the settings: show the screen from {@link #createSettingsScreen}.
 */
public final class KeybindHarmonyApi {
    private KeybindHarmonyApi() {}

    /** True once the game has started far enough for the other methods. */
    public static boolean isReady() {
        return KeybindHarmony.platform() != null;
    }

    /** True while the player holds a shared key and sees the list. */
    public static boolean isOpen() {
        return KeybindHarmony.isOpen();
    }

    /**
     * Hands drawing over to you. While {@code active} says true, Keybind Harmony draws nothing by itself.
     * Pass null to give drawing back.
     */
    public static void setExternalRenderer(BooleanSupplier active) {
        KeybindHarmony.setExternalRenderer(active);
    }

    /** Width at scale 1 of the open list, or of an example list while closed. */
    public static int width() {
        return KeybindHarmony.currentBox().width;
    }

    /** Height at scale 1 of the open list, or of an example list while closed. */
    public static int height() {
        return KeybindHarmony.currentBox().height;
    }

    /**
     * Draws the list with its top left corner at (x, y).
     *
     * @param graphics what the game draws with: GuiGraphicsExtractor (26.1+), GuiGraphics (1.20 to 1.21.11),
     *                 PoseStack (1.16 to 1.19.4), or null (1.15.2 and older)
     * @param example  also draw an example list while closed; meant for HUD editors
     */
    public static void render(Object graphics, float x, float y, float scale, boolean example) {
        if (!KeybindHarmony.isOpen() && !example) return;
        KeybindHarmony.drawAt(KeybindHarmony.platform().surface(graphics), x, y, scale, example);
    }

    /** The settings screen (a Screen, or a GuiScreen on 1.12.2). The parent is shown again when it closes; it may be null. */
    public static Object createSettingsScreen(Object parentScreen) {
        return KeybindHarmony.platform().createSettings(parentScreen);
    }

    public static boolean isEnabled() {
        return KeybindHarmony.config().enabled;
    }

    public static void setEnabled(boolean enabled) {
        KeybindHarmony.config().enabled = enabled;
        KeybindHarmony.saveConfig();
    }

    /** Size of the list, 0.5 to 2. */
    public static float scale() {
        return KeybindHarmony.config().scale;
    }

    public static void setScale(float scale) {
        KeybindHarmony.config().scale = Shapes.clamp(scale, HarmonyConfig.MIN_SCALE, HarmonyConfig.MAX_SCALE);
        KeybindHarmony.saveConfig();
    }

    /** Opacity of the list, 0.2 to 1. */
    public static float opacity() {
        return KeybindHarmony.config().opacity;
    }

    public static void setOpacity(float opacity) {
        KeybindHarmony.config().opacity = Shapes.clamp(opacity, HarmonyConfig.MIN_OPACITY, 1f);
        KeybindHarmony.saveConfig();
    }

    /** Puts the list at a share of the free space: 0 = left or top edge, 0.5 = centred, 1 = right or bottom edge. */
    public static void setPosition(float x, float y) {
        HarmonyConfig config = KeybindHarmony.config();
        config.customPosition = true;
        config.hudX = Shapes.clamp(x, 0f, 1f);
        config.hudY = Shapes.clamp(y, 0f, 1f);
        KeybindHarmony.saveConfig();
    }

    /** Puts the list back next to the crosshair. */
    public static void resetPosition() {
        KeybindHarmony.config().customPosition = false;
        KeybindHarmony.saveConfig();
    }
}