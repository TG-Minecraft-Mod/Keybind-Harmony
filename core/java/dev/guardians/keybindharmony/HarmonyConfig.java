package dev.guardians.keybindharmony;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

/** Settings stored in config/keybind_harmony.properties. The settings screen edits all of them. */
public final class HarmonyConfig {
    public static final float MIN_SCALE = 0.5f;
    public static final float MAX_SCALE = 2.0f;
    public static final float MIN_OPACITY = 0.2f;

    private static final String[] EXPECTED_KEYS = {
            "enabled", "ignoredKeys", "tapRunsLastPick", "invertScroll", "rightClickCancels",
            "hudPosition", "hudX", "hudY", "scale", "opacity",
            "backgroundColor", "highlightColor", "textColor", "advancedSettings"
    };

    private static final String DEFAULT_IGNORED = String.join(",",
            "key.keyboard.w", "key.keyboard.a", "key.keyboard.s", "key.keyboard.d",
            "key.keyboard.space", "key.keyboard.left.shift", "key.keyboard.left.control",
            "key.keyboard.tab", "key.keyboard.escape");

    public boolean enabled = true;
    /** Keys (by name, for example key.keyboard.r or key.mouse.middle) that never open the list. */
    public Set<String> ignoredKeys = parseList(DEFAULT_IGNORED);
    /** A quick tap (no scrolling) runs the last action picked for that key. */
    public boolean tapRunsLastPick = true;
    /** Flip the scroll direction. */
    public boolean invertScroll = false;
    /** Right click closes the open list and runs nothing. */
    public boolean rightClickCancels = true;

    /** False: next to the crosshair. True: at hudX, hudY. */
    public boolean customPosition = false;
    /** Position as a share of the free space: 0 = left or top edge, 0.5 = centred, 1 = right or bottom edge. */
    public float hudX = 0.5f;
    public float hudY = 0.5f;
    public float scale = 1.0f;
    /** Opacity of the whole list. */
    public float opacity = 1.0f;

    /** Its alpha is the opacity of the background alone. */
    public int backgroundColor = 0xD8141820;
    public int highlightColor = 0xFFFFD24A;
    public int textColor = 0xFFE6ECF5;

    /** The settings screen shows everything instead of the basics. */
    public boolean advancedSettings = false;

    public static HarmonyConfig load(Path file) {
        HarmonyConfig cfg = new HarmonyConfig();
        Properties p = new Properties();
        boolean needsSave = !Files.exists(file);
        if (!needsSave) {
            try (Reader r = Files.newBufferedReader(file)) {
                p.load(r);
            } catch (IOException | IllegalArgumentException e) {
                KeybindHarmony.LOGGER.warn("Could not read {}, using defaults", file, e);
                needsSave = true;
            }
        }
        if (!needsSave) {
            for (String key : EXPECTED_KEYS) {
                if (!p.containsKey(key)) {
                    needsSave = true;
                    break;
                }
            }
        }
        cfg.enabled = parseBool(p, "enabled", cfg.enabled);
        cfg.ignoredKeys = parseList(p.getProperty("ignoredKeys", DEFAULT_IGNORED));
        cfg.tapRunsLastPick = parseBool(p, "tapRunsLastPick", cfg.tapRunsLastPick);
        cfg.invertScroll = parseBool(p, "invertScroll", cfg.invertScroll);
        cfg.rightClickCancels = parseBool(p, "rightClickCancels", cfg.rightClickCancels);
        cfg.customPosition = "custom".equalsIgnoreCase(p.getProperty("hudPosition", "auto").trim());
        cfg.hudX = parseFloat(p, "hudX", cfg.hudX, 0f, 1f);
        cfg.hudY = parseFloat(p, "hudY", cfg.hudY, 0f, 1f);
        cfg.scale = parseFloat(p, "scale", cfg.scale, MIN_SCALE, MAX_SCALE);
        cfg.opacity = parseFloat(p, "opacity", cfg.opacity, MIN_OPACITY, 1f);
        cfg.backgroundColor = parseColor(p.getProperty("backgroundColor"), cfg.backgroundColor);
        cfg.highlightColor = parseColor(p.getProperty("highlightColor"), cfg.highlightColor);
        cfg.textColor = parseColor(p.getProperty("textColor"), cfg.textColor);
        cfg.advancedSettings = parseBool(p, "advancedSettings", cfg.advancedSettings);
        if (needsSave) cfg.save(file); // writes missing keys so every option can be seen in the file
        return cfg;
    }

    public void save(Path file) {
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("ignoredKeys", String.join(",", ignoredKeys));
        p.setProperty("tapRunsLastPick", Boolean.toString(tapRunsLastPick));
        p.setProperty("invertScroll", Boolean.toString(invertScroll));
        p.setProperty("rightClickCancels", Boolean.toString(rightClickCancels));
        p.setProperty("hudPosition", customPosition ? "custom" : "auto");
        p.setProperty("hudX", decimal(hudX));
        p.setProperty("hudY", decimal(hudY));
        p.setProperty("scale", decimal(scale));
        p.setProperty("opacity", decimal(opacity));
        p.setProperty("backgroundColor", String.format(Locale.ROOT, "0x%08X", backgroundColor));
        p.setProperty("highlightColor", String.format(Locale.ROOT, "0x%08X", highlightColor));
        p.setProperty("textColor", String.format(Locale.ROOT, "0x%08X", textColor));
        p.setProperty("advancedSettings", Boolean.toString(advancedSettings));
        Path tmp = file.resolveSibling(file.getFileName() + ".part");
        try {
            Path parent = file.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (Writer w = Files.newBufferedWriter(tmp)) {
                p.store(w, "Keybind Harmony settings (easier: Mods list > Keybind Harmony > settings)");
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            KeybindHarmony.LOGGER.warn("Could not write {}", file, e);
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException ignored) {
                // Keep the original write error in the log.
            }
        }
    }

    private static String decimal(float v) {
        return String.format(Locale.ROOT, "%.4f", v);
    }

    private static boolean parseBool(Properties p, String key, boolean fallback) {
        String s = p.getProperty(key);
        return s == null ? fallback : Boolean.parseBoolean(s.trim());
    }

    private static float parseFloat(Properties p, String key, float fallback, float min, float max) {
        String s = p.getProperty(key);
        if (s == null) return fallback;
        try {
            float v = Float.parseFloat(s.trim());
            return !Float.isFinite(v) ? fallback : Math.max(min, Math.min(max, v));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static Set<String> parseList(String s) {
        return Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static int parseColor(String s, int fallback) {
        if (s == null) return fallback;
        try {
            String t = s.trim().toLowerCase(Locale.ROOT);
            if (t.startsWith("0x")) t = t.substring(2);
            if (t.startsWith("#")) t = t.substring(1);
            return (int) Long.parseLong(t, 16);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}