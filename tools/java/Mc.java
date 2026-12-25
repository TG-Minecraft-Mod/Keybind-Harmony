import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.tinyremapper.IMappingProvider;
import net.fabricmc.tinyremapper.TinyRemapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;

/** Downloads Minecraft and its names from their official places and keeps them in a cache folder. Nothing of it is shipped. */
final class Mc {
    static final Path CACHE = Path.of(System.getenv().getOrDefault("KEYBIND_HARMONY_DATA", "build"), "cache").toAbsolutePath();
    private static final HttpClient HTTP = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final Map<Object, Object> LOCKS = new ConcurrentHashMap<>();
    private static JsonObject manifest;

    static Path download(String url, Path to, String sha1) throws IOException {
        synchronized (LOCKS.computeIfAbsent(to, k -> new Object())) {
            if (Files.exists(to)) return to;
            Files.createDirectories(to.getParent());
            Path part = to.resolveSibling(to.getFileName() + ".part");
            for (int attempt = 1; ; attempt++) {
                try {
                    HttpResponse<Path> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofFile(part));
                    if (r.statusCode() != 200) throw new IOException(r.statusCode() + " for " + url);
                    if (sha1 != null && !sha1.equals(sha1(part))) throw new IOException("Damaged download: " + url);
                    break;
                } catch (InterruptedException e) {
                    throw new IOException(e);
                } catch (IOException e) {
                    if (attempt == 3) throw e;
                }
            }
            Files.move(part, to, StandardCopyOption.REPLACE_EXISTING);
            return to;
        }
    }

    static String sha1(Path f) throws IOException {
        try (InputStream in = Files.newInputStream(f)) {
            MessageDigest d = MessageDigest.getInstance("SHA-1");
            byte[] buf = new byte[1 << 16];
            for (int n; (n = in.read(buf)) > 0; ) d.update(buf, 0, n);
            return HexFormat.of().formatHex(d.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    private static JsonObject json(Path f) throws IOException {
        return JsonParser.parseString(Files.readString(f)).getAsJsonObject();
    }

    private static synchronized JsonObject manifest() throws IOException {
        if (manifest == null) manifest = json(download("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json", CACHE.resolve("manifest.json"), null));
        return manifest;
    }

    /** All full releases from first to last, oldest first. */
    static List<String> releases(String first, String last) throws IOException {
        List<String> out = new ArrayList<>();
        boolean in = false;
        for (JsonElement e : manifest().getAsJsonArray("versions")) {
            JsonObject v = e.getAsJsonObject();
            if (!v.get("type").getAsString().equals("release")) continue;
            String id = v.get("id").getAsString();
            if (id.equals(last)) in = true;
            if (in) out.add(id);
            if (id.equals(first)) break;
        }
        Collections.reverse(out);
        return out;
    }

    private static JsonObject info(String version) throws IOException {
        for (JsonElement e : manifest().getAsJsonArray("versions")) {
            JsonObject v = e.getAsJsonObject();
            if (v.get("id").getAsString().equals(version)) {
                return json(download(v.get("url").getAsString(), CACHE.resolve("mc").resolve(version).resolve("info.json"), null));
            }
        }
        throw new IOException("Unknown Minecraft version " + version);
    }

    /** The client as Mojang ships it. */
    static Path client(String version) throws IOException {
        JsonObject d = info(version).getAsJsonObject("downloads").getAsJsonObject("client");
        String sha = d.get("sha1").getAsString();
        String gradle = System.getenv("GRADLE_USER_HOME");
        Path home = gradle != null ? Path.of(gradle) : Path.of(System.getProperty("user.home"), ".gradle");
        Path loom = home.resolve("caches").resolve("fabric-loom").resolve(version).resolve("minecraft-client.jar");
        if (Files.exists(loom) && sha.equals(sha1(loom))) return loom;
        return download(d.get("url").getAsString(), CACHE.resolve("mc").resolve(version).resolve("client.jar"), sha);
    }

    static boolean shipsReadable(String version) {
        return Integer.parseInt(version.split("\\.")[0]) >= 26;
    }

    static List<Path> libraries(String version) throws IOException {
        List<Path> out = new ArrayList<>();
        for (JsonElement e : info(version).getAsJsonArray("libraries")) {
            JsonObject l = e.getAsJsonObject();
            if (l.get("name").getAsString().contains(":natives-") || !l.has("downloads")) continue;
            JsonObject a = l.getAsJsonObject("downloads").getAsJsonObject("artifact");
            if (a == null) continue;
            Path p = CACHE.resolve("libs").resolve(a.get("path").getAsString());
            if (!out.contains(p)) out.add(download(a.get("url").getAsString(), p, a.get("sha1").getAsString()));
        }
        return out;
    }

    /** What Forge for 1.12.2 brings along itself. */
    static List<Path> forge12Libraries() throws IOException {
        List<Path> out = new ArrayList<>();
        for (String p : new String[]{"org/ow2/asm/asm-debug-all/5.2/asm-debug-all-5.2.jar", "net/minecraft/launchwrapper/1.12/launchwrapper-1.12.jar"}) {
            String from = p.startsWith("org") ? "https://repo1.maven.org/maven2/" : "https://libraries.minecraft.net/";
            out.add(download(from + p, CACHE.resolve("libs").resolve(p), null));
        }
        return out;
    }

    static Names official(String version) throws IOException {
        JsonObject m = info(version).getAsJsonObject("downloads").getAsJsonObject("client_mappings");
        if (m == null) throw new IOException("Mojang has no names for " + version);
        return Names.official(download(m.get("url").getAsString(), CACHE.resolve("mc").resolve(version).resolve("client.txt"), m.get("sha1").getAsString()));
    }

    static Names intermediary(String version) throws IOException {
        return Names.intermediary(download("https://maven.fabricmc.net/net/fabricmc/intermediary/" + version + "/intermediary-" + version + "-v2.jar",
                CACHE.resolve("mc").resolve(version).resolve("intermediary.jar"), null));
    }

    static Names srg(String version) throws IOException {
        Path zip = download("https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_config/" + version + "/mcp_config-" + version + ".zip",
                CACHE.resolve("mc").resolve(version).resolve("mcp.zip"), null);
        return Names.srg(zip, Integer.parseInt(version.split("\\.")[1]) >= 17 ? official(version) : null);
    }

    static Names mcp12() throws IOException {
        return Names.mcp(srg("1.12.2"), download("https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_stable/39-1.12/mcp_stable-39-1.12.zip",
                CACHE.resolve("mc").resolve("1.12.2").resolve("mcp-names.zip"), null));
    }

    /** The client with readable names, to compile against. */
    static Path readable(String version) throws IOException {
        if (shipsReadable(version)) return client(version);
        synchronized (LOCKS.computeIfAbsent(version, k -> new Object())) {
            Path out = CACHE.resolve("mc").resolve(version).resolve("readable.jar");
            if (Files.exists(out)) return out;
            List<Path> in = new ArrayList<>(List.of(client(version)));
            Names names;
            if (version.equals("1.12.2")) {
                names = mcp12();
                String forge = "1.12.2-14.23.5.2859";
                in.add(download("https://maven.minecraftforge.net/net/minecraftforge/forge/" + forge + "/forge-" + forge + "-universal.jar",
                        CACHE.resolve("mc").resolve(version).resolve("forge.jar"), null));
            } else {
                names = official(version);
            }
            System.out.println("Renaming Minecraft " + version);
            Path part = out.resolveSibling("readable.part");
            remap(names.fromShipped(), in, List.of(), part, false);
            Files.move(part, out, StandardCopyOption.REPLACE_EXISTING);
            return out;
        }
    }

    /** Writes the classes of all inputs, renamed, into one jar. */
    static void remap(IMappingProvider names, List<Path> in, List<Path> classpath, Path out, boolean mixins) throws IOException {
        TinyRemapper.Builder b = TinyRemapper.newRemapper().withMappings(names).ignoreFieldDesc(true).ignoreConflicts(true).threads(4);
        if (mixins) b.extension(new net.fabricmc.tinyremapper.extension.mixin.MixinExtension());
        TinyRemapper r = b.build();
        try {
            r.readClassPath(classpath.toArray(new Path[0]));
            for (Path p : in) r.readInputs(p);
            Map<String, byte[]> done = new ConcurrentHashMap<>();
            r.apply((name, bytes) -> done.put(name, bytes));
            writeJar(out, done);
        } finally {
            r.finish();
        }
    }

    static void writeJar(Path out, Map<String, byte[]> classes) throws IOException {
        Files.createDirectories(out.getParent());
        try (OutputStream o = Files.newOutputStream(out); JarOutputStream jar = new JarOutputStream(o)) {
            for (Map.Entry<String, byte[]> e : new java.util.TreeMap<>(classes).entrySet()) {
                jar.putNextEntry(new ZipEntry(e.getKey() + ".class"));
                jar.write(e.getValue());
                jar.closeEntry();
            }
        }
    }

    static FileSystem open(Path jar) throws IOException {
        return FileSystems.newFileSystem(jar);
    }
}
