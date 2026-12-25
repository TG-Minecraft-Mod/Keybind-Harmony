import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.tools.ToolProvider;

/** Builds one jar per loader and naming, each for as many Minecraft versions as possible. See build.gradle. */
public final class Build {
    /** Names used inside the jar: READABLE = Minecraft's own, FABRIC = intermediary, SRG = older Forge. */
    enum Naming { READABLE, FABRIC, SRG }

    record Unit(String dir, String version) {}

    record Target(String id, String loader, Naming naming, String first, String last, String loaderMin, String fabricRange, String tomlRange, List<Unit> units) {
        String file(String modVersion) {
            return "keybind_harmony-" + id + "-" + modVersion + "-mc" + (first.equals(last) ? first : first + "-" + last) + ".jar";
        }
    }

    private static List<Unit> units(String... dirAtVersion) {
        return Arrays.stream(dirAtVersion).map(s -> new Unit(s.substring(0, s.indexOf('@')), s.substring(s.indexOf('@') + 1))).toList();
    }

    private static final String[] NEW = {"e26_1@26.1.2", "e26_2@26.2", "e26_3@26.3", "e26_4@26.4.1"};

    private static List<Unit> andNew(String... older) {
        return units(Stream.concat(Arrays.stream(older), Arrays.stream(NEW)).toArray(String[]::new));
    }

    static final List<Target> TARGETS = List.of(
            new Target("fabric-quilt", "fabric", Naming.READABLE, "26.1", "26.4.1", "", ">=26.1- <26.5-", "",
                    andNew("common@26.1.2", "keypress@26.1.2")),
            new Target("fabric-quilt", "fabric", Naming.FABRIC, "1.14", "1.21.11", "", ">=1.14 <=1.21.11", "",
                    units("common@1.16.5", "e14@1.14.4", "e16@1.16.5", "e20_draw@1.20.1", "e20@1.20.1", "e20_2@1.20.4", "e21@1.21.1", "e21_6@1.21.8", "keypress@1.21.11", "e21_9@1.21.11")),
            new Target("neoforge", "neoforge", Naming.READABLE, "1.20.2", "26.4.1", "20.2", "", "[1.20.2,26.5)",
                    andNew("common@1.21.1", "e20_draw@1.20.4", "e20_2@1.20.4", "e21@1.21.1", "e21_6@1.21.8", "keypress@1.21.11", "e21_9@1.21.11")),
            new Target("forge", "forge", Naming.READABLE, "1.20.6", "26.4.1", "50", "", "[1.20.6,26.5)",
                    andNew("common@1.21.1", "e20_draw@1.20.6", "e20_2@1.20.6", "e21@1.21.1", "e21_6@1.21.8", "keypress@1.21.11", "e21_9@1.21.11")),
            new Target("forge", "forge", Naming.SRG, "1.17.1", "1.20.4", "37", "", "[1.17.1,1.20.5)",
                    units("common@1.18.2", "e16@1.18.2", "e20_draw@1.20.1", "e20@1.20.1", "e20_2@1.20.4")),
            new Target("forge", "forge", Naming.SRG, "1.15.2", "1.16.5", "31", "", "[1.15.2,1.17)",
                    units("common@1.16.5", "e14@1.15.2", "e16@1.16.5")),
            new Target("forge", "forge12", Naming.SRG, "1.12.2", "1.12.2", "", "", "",
                    units("e12@1.12.2")));

    private final Path root;
    private final String modVersion;
    private final Path work = Mc.CACHE.resolve("work");

    private Build(Path root, String modVersion) {
        this.root = root;
        this.modVersion = modVersion;
    }

    public static void main(String[] args) throws Exception {
        List<String> rest = new ArrayList<>(Arrays.asList(args).subList(2, args.length));
        boolean build = rest.remove("build");
        boolean check = rest.remove("check");
        Build b = new Build(Path.of(args[0]), args[1]);
        List<Target> targets = TARGETS.stream().filter(t -> rest.isEmpty() || rest.contains(t.first())).toList();
        List<String> problems = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            if (build) {
                List<Future<?>> jobs = new ArrayList<>();
                for (Target t : targets) jobs.add(pool.submit(() -> { b.build(t); return null; }));
                for (int i = 0; i < jobs.size(); i++) {
                    try {
                        jobs.get(i).get();
                    } catch (java.util.concurrent.ExecutionException e) {
                        problems.add(targets.get(i).file(b.modVersion) + ": " + e.getCause());
                        if (!(e.getCause() instanceof IllegalStateException)) e.getCause().printStackTrace();
                    }
                }
            }
            if (check && problems.isEmpty()) {
                List<Future<List<String>>> jobs = new ArrayList<>();
                for (Target t : targets) {
                    if (t.loader().equals("forge12")) continue; // one version only: the compiler already checked it
                    Path jar = b.root.resolve("jars").resolve(t.file(b.modVersion));
                    for (String v : Mc.releases(t.first(), t.last())) jobs.add(pool.submit(() -> new Linkage(jar, t.naming(), t.loader(), v).run()));
                }
                int clean = 0;
                for (Future<List<String>> j : jobs) {
                    List<String> found = j.get();
                    if (found.isEmpty()) clean++;
                    problems.addAll(found);
                }
                System.out.println("Checked " + jobs.size() + " jar and Minecraft pairs, " + clean + " clean");
            }
        } finally {
            pool.shutdown();
        }
        problems.forEach(System.out::println);
        if (!problems.isEmpty()) System.exit(1);
    }

    private Names runtime(Target t, String version) throws IOException {
        return t.naming() == Naming.FABRIC ? Mc.intermediary(version) : Mc.srg(version);
    }

    private void build(Target t) throws Exception {
        Path dir = work.resolve(t.id() + "-" + t.first());
        deleteTree(dir);
        Map<String, byte[]> entries = new TreeMap<>();
        List<Path> done = new ArrayList<>();
        Path stubs = dir.resolve("stubs");

        Path core = dir.resolve("core");
        compile(t, core, List.of(root.resolve("core/java")), Mc.libraries("1.12.2"));
        done.add(core);
        addClasses(entries, core);

        String mainVersion = t.units().get(0).version();
        for (Unit u : t.units()) unit(t, u.dir(), u.version(), List.of(root.resolve("mc").resolve(u.dir())), dir, done, entries);
        if (!t.loader().equals("forge12")) {
            List<Path> cp = new ArrayList<>(Mc.libraries(mainVersion));
            cp.add(Mc.readable(mainVersion));
            compile(t, stubs, List.of(root.resolve("stubs")), cp);
            done.add(stubs);
            unit(t, "loader", mainVersion, List.of(root.resolve("loaders").resolve(t.loader()).resolve("java")), dir, done, entries);
            if (t.loader().equals("fabric") && t.naming() == Naming.READABLE) {
                Path oneConfig = dir.resolve("e26_oneconfig_stubs");
                cp.addAll(done);
                compile(t, oneConfig, List.of(root.resolve("loaders/oneconfig/stubs")), cp);
                done.add(oneConfig);
                unit(t, "e26_oneconfig", mainVersion, List.of(root.resolve("loaders/oneconfig/java")), dir, done, entries);
            }
        }

        addFiles(entries, root.resolve("resources"), t);
        addFiles(entries, root.resolve("loaders").resolve(t.loader()).resolve("resources"), t);
        if (t.loader().equals("forge12")) entries.remove("keybind_harmony.mixins.json");
        StringBuilder mf = new StringBuilder("Manifest-Version: 1.0\r\nImplementation-Title: Keybind Harmony\r\nImplementation-Version: " + modVersion + "\r\n");
        if (t.loader().equals("forge") || t.loader().equals("neoforge")) mf.append("MixinConfigs: keybind_harmony.mixins.json\r\n");
        if (t.loader().equals("forge12")) mf.append("FMLCorePlugin: dev.guardians.keybindharmony.mc12.asm.CorePlugin\r\nFMLCorePluginContainsFMLMod: true\r\nForceLoadAsMod: true\r\n");
        byte[] manifest = mf.append("\r\n").toString().getBytes(StandardCharsets.UTF_8);

        Path out = root.resolve("jars").resolve(t.file(modVersion));
        Files.createDirectories(out.getParent());
        try (OutputStream o = Files.newOutputStream(out); ZipOutputStream zip = new ZipOutputStream(o)) {
            put(zip, "META-INF/MANIFEST.MF", manifest);
            for (Map.Entry<String, byte[]> e : entries.entrySet()) put(zip, e.getKey(), e.getValue());
        }
        System.out.println("Built " + out.getFileName() + " (" + Files.size(out) / 1024 + " KB)");
    }

    /** Compiles one folder against one Minecraft version and gives it the names of the running game. */
    private void unit(Target t, String name, String version, List<Path> sources, Path dir, List<Path> done, Map<String, byte[]> entries) throws Exception {
        List<Path> cp = new ArrayList<>(done);
        cp.add(Mc.readable(version));
        cp.addAll(Mc.libraries(version));
        cp.addAll(t.loader().equals("forge12") ? Mc.forge12Libraries() : tools());
        Path classes = dir.resolve(name);
        compile(t, classes, sources, cp);
        Path result = classes;
        if (t.naming() != Naming.READABLE) {
            result = dir.resolve(name + ".jar");
            List<Path> see = new ArrayList<>(done);
            see.add(Mc.readable(version));
            Names readable = version.equals("1.12.2") ? Mc.mcp12() : Mc.official(version);
            Mc.remap(readable.to(runtime(t, version)), List.of(classes), see, result, true);
        }
        done.add(classes);
        addClasses(entries, result);
    }

    /** Mixin and Fabric Loader, from this tool's own class path. */
    private static List<Path> tools() {
        return Arrays.stream(System.getProperty("java.class.path").split(java.io.File.pathSeparator))
                .filter(p -> p.contains("sponge-mixin") || p.contains("fabric-loader") || p.contains("asm")).map(Path::of).toList();
    }

    private static void compile(Target t, Path out, List<Path> sources, List<Path> classpath) throws IOException {
        // Minecraft classes that are records need a newer Java library to compile against; the result still is Java 8 code.
        boolean records = out.getFileName().toString().matches("e21_.*|e26_.*|keypress");
        List<String> args = new ArrayList<>(records ? List.of("-source", "8", "-target", "8") : List.of("--release", "8"));
        args.addAll(List.of("-proc:none", "-nowarn", "-Xlint:-options", "-encoding", "UTF-8", "-g", "-d", out.toString(), "-cp", classpath.stream().map(Path::toString).collect(Collectors.joining(java.io.File.pathSeparator))));
        for (Path s : sources) {
            try (Stream<Path> files = Files.walk(s)) {
                files.map(Path::toString).filter(f -> f.endsWith(".java")).forEach(args::add);
            }
        }
        Files.createDirectories(out);
        java.io.ByteArrayOutputStream err = new java.io.ByteArrayOutputStream();
        if (ToolProvider.getSystemJavaCompiler().run(null, err, err, args.toArray(new String[0])) != 0) {
            throw new IllegalStateException(out.getFileName() + " does not compile\n" + err);
        }
    }

    private static void addClasses(Map<String, byte[]> entries, Path from) throws IOException {
        if (Files.isDirectory(from)) {
            addTree(entries, from);
        } else {
            try (java.nio.file.FileSystem fs = Mc.open(from)) {
                addTree(entries, fs.getPath("/"));
            }
        }
    }

    private static void addTree(Map<String, byte[]> entries, Path dir) throws IOException {
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path p : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                entries.put(dir.relativize(p).toString().replace('\\', '/'), Files.readAllBytes(p));
            }
        }
    }

    private void addFiles(Map<String, byte[]> entries, Path dir, Target t) throws IOException {
        Map<String, byte[]> files = new TreeMap<>();
        addTree(files, dir);
        files.forEach((name, bytes) -> {
            if (!name.endsWith(".png")) {
                String s = new String(bytes, StandardCharsets.UTF_8).replace("${version}", modVersion).replace("${fabricRange}", t.fabricRange())
                        .replace("${tomlRange}", t.tomlRange()).replace("${loaderMin}", t.loaderMin())
                        // 1.21.9 and newer refuse a range that starts below 15, and both ranges must end the same (NeoForge reads them as resources and as data); the older Forge versions only know pack_format
                        .replace("${packFormat}", t.naming() == Naming.READABLE ? "18" : "6")
                        .replace("${supportedFormats}", t.naming() == Naming.READABLE ? "\"supported_formats\": [18, 999],\n    " : "");
                bytes = s.getBytes(StandardCharsets.UTF_8);
            }
            entries.put(name, bytes);
        });
    }

    private static void put(ZipOutputStream zip, String name, byte[] bytes) throws IOException {
        ZipEntry e = new ZipEntry(name);
        e.setTimeLocal(java.time.LocalDateTime.of(2026, 1, 1, 0, 0)); // same input, same jar
        CRC32 crc = new CRC32();
        crc.update(bytes);
        zip.putNextEntry(e);
        zip.write(bytes);
        zip.closeEntry();
    }

    private static void deleteTree(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path p : files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
