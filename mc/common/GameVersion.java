package dev.guardians.keybindharmony.mc;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds the running Minecraft version and what this mod needs for it, without loading any game class. */
public final class GameVersion {
    /** First version, Era class, mixins that only fit that range. The last row that is not newer than the game wins. */
    private static final String[][] ERAS = {
            {"1.14", "Era14", "HudMixin14"},
            {"1.16", "Era16", "HudMixin16"},
            {"1.20", "Era20", "HudMixin20"},
            {"1.20.2", "Era20_2", "HudMixin20"},
            {"1.21", "Era20_2", "HudMixin21"},
            {"1.21.6", "Era21_6", "HudMixin21"},
            {"1.21.9", "Era21_9", "HudMixin21", "KeyPressMixin"},
            {"26.1", "Era26_1", "HudMixin26_1", "KeyPressMixin"},
            {"26.2", "Era26_2", "HudMixin26_2"},
            {"26.3", "Era26_3", "HudMixin26_2"},
            {"26.4", "Era26_4", "HudMixin26_4"},
    };
    private static String running;

    private GameVersion() {}

    static synchronized String running() {
        if (running == null) running = detect();
        return running;
    }

    /** The row of {@link #ERAS} for a version such as 1.21.11 or 26.4-snapshot-2. */
    public static String[] eraOf(String version) {
        String[] best = ERAS[0];
        for (String[] row : ERAS) {
            if (compare(row[0], version) <= 0) best = row;
        }
        return best;
    }

    static boolean atLeast(String version) {
        return compare(version, running()) <= 0;
    }

    private static int compare(String a, String b) {
        int[] x = numbers(a);
        int[] y = numbers(b);
        for (int i = 0; i < 3; i++) {
            if (x[i] != y[i]) return x[i] < y[i] ? -1 : 1;
        }
        return 0;
    }

    private static int[] numbers(String version) {
        int[] out = new int[3];
        Matcher m = Pattern.compile("^(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?").matcher(version);
        if (m.find()) {
            for (int i = 0; i < 3; i++) {
                if (m.group(i + 1) != null) out[i] = Integer.parseInt(m.group(i + 1));
            }
        }
        return out;
    }

    private static String detect() {
        String found = fromFabric();
        if (found == null) found = fromForge("net.neoforged.fml.loading.FMLLoader");
        if (found == null) found = fromForge("net.minecraftforge.fml.loading.FMLLoader");
        if (found == null) found = fromVersionFile();
        if (found == null) throw new IllegalStateException("Keybind Harmony could not find the Minecraft version");
        return found;
    }

    /** Also right on Quilt. */
    private static String fromFabric() {
        try {
            Class<?> loader = Class.forName("net.fabricmc.loader.api.FabricLoader");
            Object instance = loader.getMethod("getInstance").invoke(null);
            Object game = ((java.util.Optional<?>) loader.getMethod("getModContainer", String.class).invoke(instance, "minecraft")).get();
            Object meta = Class.forName("net.fabricmc.loader.api.ModContainer").getMethod("getMetadata").invoke(game);
            Object version = Class.forName("net.fabricmc.loader.api.metadata.ModMetadata").getMethod("getVersion").invoke(meta);
            return (String) Class.forName("net.fabricmc.loader.api.Version").getMethod("getFriendlyString").invoke(version);
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    private static String fromForge(String className) {
        Class<?> loader;
        try {
            loader = Class.forName(className);
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
        Object current = null;
        try {
            current = loader.getMethod("getCurrent").invoke(null);
        } catch (Exception | LinkageError ignored) {
            // older loaders are static
        }
        for (String name : new String[]{"versionInfo", "getVersionInfo"}) {
            try {
                Object info = loader.getMethod(name).invoke(current);
                return (String) info.getClass().getMethod("mcVersion").invoke(info);
            } catch (Exception | LinkageError ignored) {
                // next way
            }
        }
        try {
            Field f = loader.getDeclaredField("mcVersion"); // Forge 1.15 and 1.16
            f.setAccessible(true);
            return (String) f.get(null);
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    private static String fromVersionFile() {
        try (InputStream in = GameVersion.class.getResourceAsStream("/version.json")) {
            if (in == null) return null;
            StringBuilder text = new StringBuilder();
            Reader r = new InputStreamReader(in, StandardCharsets.UTF_8);
            for (int c; (c = r.read()) >= 0; ) text.append((char) c);
            Matcher m = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"").matcher(text);
            return m.find() ? m.group(1) : null;
        } catch (java.io.IOException e) {
            return null;
        }
    }
}
