package dev.guardians.keybindharmony;

import java.nio.file.Path;

/**
 * Everything the mod needs from the game. One implementation per Minecraft generation, so the rest never touches
 * Minecraft classes. Keys and actions (key mappings) are passed around as plain objects.
 */
public interface HarmonyPlatform {
    Path configDir();

    boolean inWorld();

    int textWidth(String text);

    int lineHeight();

    /** Every action known to the game. */
    Iterable<?> actions();

    /** The key an action is bound to, or null when it is not bound. */
    Object keyOf(Object action);

    /** False when the action can not run right now (Forge: wrong context, or its Ctrl/Shift/Alt is not held). */
    boolean usable(Object action);

    /** True when the action also needs Ctrl, Shift or Alt (Forge only). */
    boolean hasModifier(Object action);

    /** Stable key name, for example key.keyboard.r or key.mouse.right. */
    String keyName(Object key);

    /** Key name as shown to the player. */
    String keyLabel(Object key, Object action);

    /** Stable action name, for example key.inventory. */
    String actionName(Object action);

    String actionLabel(Object action);

    void setDown(Object action, boolean down);

    /** Counts one press of the action. */
    void click(Object action);

    /** Runs an action the game handles straight from the key press (see {@link KeybindHarmony#isGlobal}). */
    void runGlobal(Object action, Object key);

    /** Wraps the drawing object of the running game version (GuiGraphics, PoseStack, ...; null where there is none). */
    HarmonySurface surface(Object graphics);

    /** Creates the settings screen. */
    Object createSettings(Object parentScreen);

    /** Leaves the settings screen and shows the screen it was opened from (may be null). */
    void closeSettings(Object parentScreen);
}