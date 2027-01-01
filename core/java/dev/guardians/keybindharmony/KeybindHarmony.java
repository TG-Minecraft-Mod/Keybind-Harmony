package dev.guardians.keybindharmony;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Keybind Harmony: when one key has several actions, holding it shows a list.
 * Scroll to pick, let go to run the picked action. Independent of loader and Minecraft version:
 * keys and actions are plain objects that only the {@link HarmonyPlatform} understands.
 */
public final class KeybindHarmony {
    public static final String MOD_ID = "keybind_harmony";
    public static final Logger LOGGER = LogManager.getLogger("Keybind Harmony");

    private static final String RIGHT_CLICK = "key.mouse.right";
    private static final float OPEN_NANOS = 110_000_000f;

    private static HarmonyPlatform platform;
    private static HarmonyConfig config = new HarmonyConfig();
    private static boolean configLoaded;
    private static boolean screenOpen;
    /** Says true while another mod draws the list (see {@link KeybindHarmonyApi#setExternalRenderer}). */
    private static BooleanSupplier externalRenderer = () -> false;

    /** Key whose list is open, or null when closed. */
    private static Object activeKey;
    private static List<Object> actions = Collections.emptyList();
    private static String keyLabel = "";
    private static List<String> labels = Collections.emptyList();
    private static HarmonyOverlay.Box activeBox;
    private static int selected;
    private static float smoothSelected;
    private static long openStartNanos;
    private static long lastRenderNanos;
    private static boolean scrolled;
    /** Last picked action per key name; also used for quick taps. */
    private static final Map<String, String> lastPick = new HashMap<>();

    /** Key of a cancelled list. It repeats while held, so it is ignored until it is let go. */
    private static Object cancelledKey;
    /** The right click that cancelled a list; it must not also use the held item. */
    private static Object swallowedKey;

    /** Action we pressed for the player; released two ticks later. */
    private static Object pendingRelease;
    private static int pendingReleaseTicks;
    /** Picked game-wide action waiting for the list to leave the screen, so a screenshot does not show it. */
    private static Object pendingGlobal;
    private static Object pendingGlobalKey;
    private static int pendingGlobalTicks;
    private static int framesSinceClose;
    /** Same-tick negative cache so onClick after onSet does not rescan all keybinds for single-action keys. */
    private static Object lastSingleKey;

    private KeybindHarmony() {}

    /** Called once, before any other hook. */
    public static void setPlatform(HarmonyPlatform p) {
        if (platform != null) return;
        platform = p;
        LOGGER.info("Keybind Harmony loaded");
    }

    public static HarmonyPlatform platform() {
        return platform;
    }

    private static Path configFile() {
        return platform.configDir().resolve(MOD_ID + ".properties");
    }

    static HarmonyConfig config() {
        if (!configLoaded) reloadConfig();
        return config;
    }

    /** Reads the file again, so edits made by hand show up in the settings screen. */
    static void reloadConfig() {
        configLoaded = true;
        config = HarmonyConfig.load(configFile());
    }

    static void saveConfig() {
        config().save(configFile());
    }

    static void resetConfig() {
        configLoaded = true;
        config = new HarmonyConfig();
        saveConfig();
    }

    static void setExternalRenderer(BooleanSupplier active) {
        externalRenderer = active == null ? () -> false : active;
    }

    public static boolean isOpen() {
        return activeKey != null;
    }

    // ---- input hooks ----

    /** A key or mouse button went down or up. Return true to stop the game from handling it. */
    public static boolean onSet(Object key, boolean down) {
        if (platform == null || key == null) return false;
        if (!down) {
            if (key.equals(swallowedKey)) swallowedKey = null;
            if (key.equals(cancelledKey)) cancelledKey = null;
        }
        if (isOpen()) {
            if (key.equals(activeKey)) {
                if (!down) finish(true);
                return true;
            }
            if (down && config().rightClickCancels && RIGHT_CLICK.equals(platform.keyName(key))) {
                cancelledKey = activeKey;
                swallowedKey = key;
                finish(false);
                return true;
            }
            return false;
        }
        if (!down) return false;
        if (key.equals(cancelledKey) || key.equals(swallowedKey)) return true;
        if (tryOpen(key)) return true;
        lastSingleKey = key;
        return false;
    }

    /** One press of a key or mouse button is counted. Return true to stop the game from counting it. */
    public static boolean onClick(Object key) {
        if (platform == null || key == null) return false;
        if (key.equals(activeKey) || key.equals(cancelledKey) || key.equals(swallowedKey)) return true;
        if (isOpen() || key.equals(lastSingleKey)) return false;
        if (tryOpen(key)) return true;
        lastSingleKey = key;
        return false;
    }

    /** Return true to stop the hotbar from moving. */
    public static boolean onScroll(double vertical) {
        if (!isOpen() || vertical == 0) return false;
        int dir = vertical > 0 ? -1 : 1;
        if (config().invertScroll) dir = -dir;
        int n = actions.size();
        selected = ((selected + dir) % n + n) % n;
        scrolled = true;
        return true;
    }

    // ---- tick and frame hooks ----

    public static void onTick(boolean hasScreen) {
        if (platform == null) return;
        lastSingleKey = null;
        screenOpen = hasScreen;
        boolean inWorld = platform.inWorld();
        if (hasScreen || !inWorld) {
            // The screen gets the key releases, so these would never clear.
            cancelledKey = null;
            swallowedKey = null;
        }
        if (pendingRelease != null && (!inWorld || --pendingReleaseTicks <= 0)) {
            platform.setDown(pendingRelease, false);
            pendingRelease = null;
        }
        if (pendingGlobal != null) {
            pendingGlobalTicks++;
            // No frames are counted while the HUD is hidden (F1), but then the list was not visible either.
            // Never capture chat or a menu opened during the delay after release.
            if (hasScreen || !inWorld) {
                pendingGlobal = null;
                pendingGlobalKey = null;
            } else if (framesSinceClose > 0 || pendingGlobalTicks > 5) {
                Object action = pendingGlobal;
                Object key = pendingGlobalKey;
                pendingGlobal = null;
                pendingGlobalKey = null;
                platform.runGlobal(action, key);
            }
        }
        // Opening chat, the inventory or any screen closes the list and runs nothing.
        if (isOpen() && (hasScreen || !inWorld)) finish(false);
    }

    /** Called once per HUD frame with the game's drawing object (null where there is none). */
    public static void onHud(Object graphics) {
        if (platform == null) return;
        if (!isOpen()) {
            if (framesSinceClose < 10) framesSinceClose++;
            return;
        }
        if (externalRenderer.getAsBoolean()) return;
        HarmonySurface g = platform.surface(graphics);
        drawOpenList(g, HarmonyOverlay.place(openBox(), config(), g.width(), g.height()));
    }

    private static HarmonyOverlay.Box openBox() {
        HarmonyConfig c = config();
        if (activeBox == null || activeBox.rightClickCancels != c.rightClickCancels) {
            activeBox = HarmonyOverlay.measure(platform, c, keyLabel, labels);
        }
        return activeBox;
    }

    private static void drawOpenList(HarmonySurface g, HarmonyOverlay.Box box) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, Math.max(0f, (now - lastRenderNanos) / 1_000_000_000f));
        lastRenderNanos = now;
        smoothSelected += (selected - smoothSelected) * (1f - (float) Math.exp(-24.0 * dt));
        if (Math.abs(selected - smoothSelected) < 0.005f) smoothSelected = selected;
        HarmonyOverlay.draw(g, platform, config(), box, keyLabel, labels, selected, smoothSelected,
                (now - openStartNanos) / OPEN_NANOS);
    }

    // ---- drawing for other mods ----

    /** Unscaled size of the open list, or of the example list while closed. */
    static HarmonyOverlay.Box currentBox() {
        return isOpen() ? openBox() : Example.get().box();
    }

    static void drawAt(HarmonySurface g, float x, float y, float scale, boolean exampleWhenClosed) {
        if (!isOpen() && !exampleWhenClosed) return;
        HarmonyOverlay.Box box = currentBox();
        box.x = x;
        box.y = y;
        box.scale = scale;
        if (isOpen()) {
            drawOpenList(g, box);
        } else {
            Example e = Example.get();
            HarmonyOverlay.draw(g, platform, config(), box, e.keyLabel, e.labels, 0, 0f, 1f);
        }
    }

    // ---- internals ----

    /**
     * Actions the game runs straight from the key press instead of through the action itself,
     * so pressing the action does nothing for them.
     */
    public static boolean isGlobal(Object action) {
        String name = platform.actionName(action);
        return "key.fullscreen".equals(name) || "key.screenshot".equals(name) || "key.friends".equals(name);
    }

    private static boolean canOpen() {
        return platform != null && config().enabled && !screenOpen && platform.inWorld();
    }

    /** True when this action has to wait in the list instead of running on press. */
    public static boolean sharesKey(Object action) {
        if (!canOpen()) return false;
        Object key = platform.keyOf(action);
        if (key == null || config().ignoredKeys.contains(platform.keyName(key))) return false;
        int plain = 0;
        int modified = 0;
        for (Object candidate : platform.actions()) {
            if (!key.equals(platform.keyOf(candidate)) || platform.actionName(candidate).startsWith("key.debug.")) continue;
            if (!platform.usable(candidate)) continue;
            if (platform.hasModifier(candidate)) {
                if (++modified >= 2) return true;
            } else {
                plain++;
            }
        }
        return modified == 0 && plain >= 2;
    }

    /** What pressing this key can run right now (when at least two match), sorted like the Controls screen. */
    private static List<Object> actionsFor(Object key) {
        if (key == null || config().ignoredKeys.contains(platform.keyName(key))) return Collections.emptyList();
        Object first = null;
        List<Object> plain = null;
        List<Object> modified = null;
        for (Object action : platform.actions()) {
            // F3 combos (key.debug.*, since 1.21.9) only act while F3 is held: never list them.
            if (!key.equals(platform.keyOf(action)) || platform.actionName(action).startsWith("key.debug.")) continue;
            if (!platform.usable(action)) continue;
            if (platform.hasModifier(action)) {
                if (modified == null) modified = new ArrayList<>(4);
                modified.add(action);
            } else if (modified == null) {
                if (first == null) {
                    first = action;
                } else {
                    if (plain == null) {
                        plain = new ArrayList<>(4);
                        plain.add(first);
                    }
                    plain.add(action);
                }
            }
        }
        // Forge runs Ctrl+R instead of R while Ctrl is held.
        List<Object> chosen = modified != null ? modified : plain;
        if (chosen == null || chosen.size() < 2) return Collections.emptyList();
        try {
            chosen.sort(null);
        } catch (RuntimeException e) {
            LOGGER.debug("Actions kept unsorted", e); // a mod's category can be unknown to the game
        }
        return chosen;
    }

    /** Every action on this key, whether or not it can run now. */
    static List<Object> boundTo(Object key) {
        List<Object> out = new ArrayList<>();
        for (Object action : platform.actions()) {
            // F3 combos (key.debug.*, since 1.21.9) only act while F3 is held: never list them.
            if (key.equals(platform.keyOf(action)) && !platform.actionName(action).startsWith("key.debug.")) out.add(action);
        }
        if (out.size() > 1) {
            try {
                out.sort(null);
            } catch (RuntimeException e) {
                LOGGER.debug("Actions kept unsorted", e); // a mod's category can be unknown to the game
            }
        }
        return out;
    }

    /** Every key with two or more actions, including keys the player switched off. */
    static List<Object> sharedKeys() {
        Map<Object, Integer> counts = new LinkedHashMap<>();
        for (Object action : platform.actions()) {
            Object key = platform.keyOf(action);
            if (key == null || platform.actionName(action).startsWith("key.debug.")) continue;
            counts.merge(key, 1, Integer::sum);
        }
        List<Object> out = new ArrayList<>();
        for (Map.Entry<Object, Integer> entry : counts.entrySet()) {
            if (entry.getValue() >= 2) out.add(entry.getKey());
        }
        out.sort((a, b) -> platform.keyName(a).compareTo(platform.keyName(b)));
        return out;
    }

    private static boolean tryOpen(Object key) {
        if (!canOpen()) return false;
        List<Object> found = actionsFor(key);
        if (found.size() < 2) return false;
        open(key, found);
        return true;
    }

    private static void open(Object key, List<Object> found) {
        lastSingleKey = null;
        activeKey = key;
        actions = found;
        scrolled = false;
        selected = 0;
        keyLabel = platform.keyLabel(key, found.get(0));
        String last = lastPick.get(platform.keyName(key));
        List<String> names = new ArrayList<>(found.size());
        for (int i = 0; i < found.size(); i++) {
            Object action = found.get(i);
            if (platform.actionName(action).equals(last)) selected = i;
            names.add(platform.actionLabel(action));
            platform.setDown(action, false); // none of the shared actions may stay held
        }
        labels = names;
        activeBox = HarmonyOverlay.measure(platform, config(), keyLabel, labels);
        smoothSelected = selected;
        openStartNanos = System.nanoTime();
        lastRenderNanos = openStartNanos;
    }

    private static void finish(boolean run) {
        Object key = activeKey;
        List<Object> list = actions;
        boolean picked = scrolled || config().tapRunsLastPick;
        activeKey = null;
        actions = Collections.emptyList();
        labels = Collections.emptyList();
        activeBox = null;
        if (!run || list.isEmpty() || !picked) return;
        Object chosen = list.get(selected);
        lastPick.put(platform.keyName(key), platform.actionName(chosen));
        if (isGlobal(chosen)) {
            pendingGlobal = chosen;
            pendingGlobalKey = key;
            pendingGlobalTicks = 0;
            framesSinceClose = 0;
        } else {
            press(chosen);
        }
    }

    /** Presses the action shortly, like a quick key tap. */
    private static void press(Object action) {
        if (pendingRelease != null) platform.setDown(pendingRelease, false);
        platform.click(action);
        platform.setDown(action, true);
        pendingRelease = action;
        pendingReleaseTicks = 2;
    }

    /** A list to show while none is open: the player's own first shared key, or made-up actions. */
    static final class Example {
        private static final int MAX_LABELS = 5;
        private static Example cached;

        final String keyLabel;
        final List<String> labels = new ArrayList<>();
        private HarmonyOverlay.Box cachedBox;

        private Example() {
            HarmonyPlatform p = platform;
            for (Object key : sharedKeys()) {
                if (config().ignoredKeys.contains(p.keyName(key))) continue;
                List<Object> found = boundTo(key);
                for (Object action : found.subList(0, Math.min(MAX_LABELS, found.size()))) labels.add(p.actionLabel(action));
                keyLabel = p.keyLabel(key, found.get(0));
                return;
            }
            keyLabel = "R";
            Collections.addAll(labels, "Open backpack", "Show map", "Zoom in");
        }

        HarmonyOverlay.Box box() {
            HarmonyConfig c = config();
            if (cachedBox == null || cachedBox.rightClickCancels != c.rightClickCancels) {
                cachedBox = HarmonyOverlay.measure(platform, c, keyLabel, labels);
            }
            return cachedBox;
        }

        static Example get() {
            if (cached == null) cached = new Example();
            return cached;
        }

        /** Keys may have changed since. */
        static void refresh() {
            cached = null;
        }
    }
}