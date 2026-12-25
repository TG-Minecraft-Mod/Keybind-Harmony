import net.fabricmc.tinyremapper.IMappingProvider;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What the classes, methods and fields of one shipped (obfuscated) Minecraft are called in one naming. */
final class Names {
    static final class Cls {
        String name;
        /** Shipped name + shipped descriptor. */
        final Map<String, String> methods = new HashMap<>();
        final Map<String, String> fields = new HashMap<>();
    }

    final Map<String, Cls> classes = new HashMap<>();

    private Cls cls(String shipped, String name) {
        Cls c = new Cls();
        c.name = name;
        classes.put(shipped, c);
        return c;
    }

    String className(String shipped) {
        Cls c = classes.get(shipped);
        return c == null ? shipped : c.name;
    }

    String desc(String d) {
        if (d.indexOf('L') < 0) return d;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < d.length(); i++) {
            char ch = d.charAt(i);
            if (ch != 'L') {
                out.append(ch);
                continue;
            }
            int end = d.indexOf(';', i);
            out.append('L').append(className(d.substring(i + 1, end))).append(';');
            i = end;
        }
        return out.toString();
    }

    /** Mojang's own names (ProGuard text file). */
    static Names official(Path file) throws IOException {
        Names n = new Names();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        Map<String, String> shippedOf = new HashMap<>();
        for (String l : lines) {
            if (l.startsWith("#") || l.startsWith(" ") || !l.endsWith(":")) continue;
            String[] p = l.substring(0, l.length() - 1).split(" -> ");
            shippedOf.put(p[0].replace('.', '/'), p[1].replace('.', '/'));
        }
        Cls c = null;
        for (String l : lines) {
            if (l.startsWith("#") || l.isEmpty()) continue;
            if (!l.startsWith(" ")) {
                String[] p = l.substring(0, l.length() - 1).split(" -> ");
                c = n.cls(p[1].replace('.', '/'), p[0].replace('.', '/'));
                continue;
            }
            String[] p = l.trim().split(" -> ");
            String left = p[0].substring(p[0].lastIndexOf(':') + 1);
            int space = left.indexOf(' ');
            String type = left.substring(0, space);
            String member = left.substring(space + 1);
            int open = member.indexOf('(');
            if (open < 0) {
                c.fields.put(p[1], member);
                continue;
            }
            StringBuilder d = new StringBuilder("(");
            String args = member.substring(open + 1, member.indexOf(')'));
            if (!args.isEmpty()) for (String a : args.split(",")) d.append(typeDesc(a, shippedOf));
            d.append(')').append(typeDesc(type, shippedOf));
            c.methods.put(p[1] + d, member.substring(0, open));
        }
        return n;
    }

    private static String typeDesc(String java, Map<String, String> shippedOf) {
        String dims = "";
        while (java.endsWith("[]")) {
            java = java.substring(0, java.length() - 2);
            dims += "[";
        }
        switch (java) {
            case "void": return dims + "V";
            case "boolean": return dims + "Z";
            case "byte": return dims + "B";
            case "char": return dims + "C";
            case "short": return dims + "S";
            case "int": return dims + "I";
            case "long": return dims + "J";
            case "float": return dims + "F";
            case "double": return dims + "D";
            default:
                String internal = java.replace('.', '/');
                return dims + "L" + shippedOf.getOrDefault(internal, internal) + ";";
        }
    }

    /** Fabric's names. */
    static Names intermediary(Path jar) throws IOException {
        Names n = new Names();
        try (FileSystem fs = FileSystems.newFileSystem(jar); BufferedReader r = Files.newBufferedReader(fs.getPath("mappings/mappings.tiny"))) {
            Cls c = null;
            for (String l; (l = r.readLine()) != null; ) {
                String[] p = l.split("\t");
                if (l.startsWith("c\t")) c = n.cls(p[1], p[2]);
                else if (l.startsWith("\tm\t")) c.methods.put(p[3] + p[2], p[4]);
                else if (l.startsWith("\tf\t")) c.fields.put(p[3], p[4]);
            }
        }
        return n;
    }

    /** Forge's SRG names. From 1.17 on Forge uses Mojang's class names, so those come from {@code classNames}. */
    static Names srg(Path zip, Names classNames) throws IOException {
        Names n = new Names();
        try (FileSystem fs = FileSystems.newFileSystem(zip); BufferedReader r = Files.newBufferedReader(fs.getPath("config/joined.tsrg"))) {
            Cls c = null;
            for (String l; (l = r.readLine()) != null; ) {
                if (l.startsWith("tsrg2") || l.startsWith("\t\t") || l.isEmpty()) continue;
                String[] p = l.trim().split(" ");
                if (!l.startsWith("\t")) {
                    if (p[0].endsWith("/")) continue;
                    c = n.cls(p[0], classNames == null ? p[1] : classNames.className(p[0]));
                } else if (p[1].startsWith("(")) {
                    c.methods.put(p[0] + p[1], p[2]);
                } else {
                    c.fields.put(p[0], p[1]);
                }
            }
        }
        return n;
    }

    /** Readable MCP names for 1.12.2, on top of its SRG names. */
    static Names mcp(Names srg, Path zip) throws IOException {
        Map<String, String> readable = new HashMap<>();
        try (FileSystem fs = FileSystems.newFileSystem(zip)) {
            for (String file : new String[]{"fields.csv", "methods.csv"}) {
                for (String l : Files.readAllLines(fs.getPath(file))) {
                    String[] p = l.split(",");
                    readable.put(p[0], p[1]);
                }
            }
        }
        Names n = new Names();
        srg.classes.forEach((shipped, from) -> {
            Cls c = n.cls(shipped, from.name);
            from.methods.forEach((k, v) -> c.methods.put(k, readable.getOrDefault(v, v)));
            from.fields.forEach((k, v) -> c.fields.put(k, readable.getOrDefault(v, v)));
        });
        return n;
    }

    /** Shipped names to these names. */
    IMappingProvider fromShipped() {
        return out -> classes.forEach((shipped, c) -> {
            out.acceptClass(shipped, c.name);
            c.methods.forEach((key, name) -> {
                int open = key.indexOf('(');
                out.acceptMethod(new IMappingProvider.Member(shipped, key.substring(0, open), key.substring(open)), name);
            });
            c.fields.forEach((key, name) -> out.acceptField(new IMappingProvider.Member(shipped, key, "I"), name));
        });
    }

    /** These names to the names the game runs with. */
    IMappingProvider to(Names runtime) {
        return out -> classes.forEach((shipped, c) -> {
            Cls r = runtime.classes.get(shipped);
            out.acceptClass(c.name, r == null ? shipped : r.name);
            if (r == null) return;
            r.methods.forEach((key, name) -> {
                String mine = c.methods.get(key);
                if (mine == null) return;
                out.acceptMethod(new IMappingProvider.Member(c.name, mine, desc(key.substring(key.indexOf('(')))), name);
            });
            r.fields.forEach((key, name) -> {
                String mine = c.fields.get(key);
                if (mine != null) out.acceptField(new IMappingProvider.Member(c.name, mine, "I"), name);
            });
        });
    }

    static List<String> list(String... s) {
        return new ArrayList<>(List.of(s));
    }
}
