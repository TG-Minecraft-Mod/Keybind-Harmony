import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Checks one jar against one Minecraft release without starting the game: every class, method and field it would use there
 * must exist and be allowed, every override must override something, and every mixin must find its target.
 */
final class Linkage {
    private static final String MINE = "dev/guardians/keybindharmony/";
    /** Uses that are guarded in the code itself. */
    /** Forge's name for Screen.render on 1.19.3 and 1.19.4. The class has a second method for the other versions; one of them has to fit. */
    private static final String LATE_RENDER = "m_86412_";
    private static final Set<String> GUARDED = Set.of("mc/McPlatform.setDown");

    private static final class Member {
        final String owner;
        final int access;

        Member(String owner, int access) {
            this.owner = owner;
            this.access = access;
        }
    }

    private static final class Cls {
        String name;
        String parent;
        List<String> interfaces = new ArrayList<>();
        int access;
        final Map<String, Integer> methods = new HashMap<>();
        final Map<String, Integer> fields = new HashMap<>();
        byte[] bytes;
    }

    private final Path jar;
    private final Build.Naming naming;
    private final String loader;
    private final String version;
    private final Map<String, Cls> game = new HashMap<>();
    private final Map<String, ClassNode> mine = new HashMap<>();
    private final Set<String> problems = new LinkedHashSet<>();
    private Names names;

    Linkage(Path jar, Build.Naming naming, String loader, String version) {
        this.jar = jar;
        this.naming = naming;
        this.loader = loader;
        this.version = version;
    }

    List<String> run() throws Exception {
        readGame();
        List<String> mixins = new ArrayList<>();
        try (FileSystem fs = Mc.open(jar)) {
            try (Stream<Path> files = Files.walk(fs.getPath("/" + MINE))) {
                for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".class"))::iterator) {
                    ClassNode n = new ClassNode();
                    new ClassReader(Files.readAllBytes(p)).accept(n, ClassReader.SKIP_DEBUG);
                    mine.put(n.name, n);
                }
            }
            String json = new String(Files.readAllBytes(fs.getPath("/keybind_harmony.mixins.json")), StandardCharsets.UTF_8);
            for (JsonElement e : JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("client")) mixins.add(e.getAsString());
        }
        String[] era;
        try (URLClassLoader cl = new URLClassLoader(new URL[]{jar.toUri().toURL()}, null)) {
            era = (String[]) cl.loadClass("dev.guardians.keybindharmony.mc.GameVersion").getMethod("eraOf", String.class).invoke(null, version);
        }
        mixins.addAll(Arrays.asList(era).subList(2, era.length));

        Deque<String> todo = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        todo.add(MINE + "mc/" + era[1]);
        for (String m : mixins) todo.add(MINE + "mc/mixin/" + m);
        for (String c : mine.keySet()) if (c.startsWith(MINE + loader + "/") && !c.contains("ModMenuEntryOld")) todo.add(c);
        while (!todo.isEmpty()) {
            String name = todo.remove();
            if (!seen.add(name)) continue;
            ClassNode n = mine.get(name);
            if (n == null) {
                problem(name, "is missing from the jar");
                continue;
            }
            checkClass(n, todo);
        }
        for (String m : mixins) {
            ClassNode n = mine.get(MINE + "mc/mixin/" + m);
            if (n != null) checkMixin(n);
        }
        return new ArrayList<>(problems);
    }

    private void problem(String where, String what) {
        problems.add("[" + jar.getFileName() + " on " + version + "] " + where.replace(MINE, "") + ": " + what);
    }

    private void readGame() throws IOException {
        if (naming == Build.Naming.FABRIC) names = Mc.intermediary(version);
        else if (naming == Build.Naming.SRG) names = Mc.srg(version);
        else if (!Mc.shipsReadable(version)) names = Mc.official(version);
        try (FileSystem fs = Mc.open(Mc.client(version)); Stream<Path> files = Files.walk(fs.getPath("/"))) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".class"))::iterator) {
                byte[] bytes = Files.readAllBytes(p);
                ClassReader r = new ClassReader(bytes);
                Names.Cls map = names == null ? null : names.classes.get(r.getClassName());
                Cls c = new Cls();
                c.name = name(r.getClassName());
                c.parent = r.getSuperName() == null ? null : name(r.getSuperName());
                c.access = r.getAccess();
                c.bytes = bytes;
                for (String i : r.getInterfaces()) c.interfaces.add(name(i));
                r.accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public org.objectweb.asm.MethodVisitor visitMethod(int access, String n, String d, String s, String[] e) {
                        c.methods.put((map == null ? n : map.methods.getOrDefault(n + d, n)) + desc(d), access);
                        return null;
                    }

                    @Override
                    public org.objectweb.asm.FieldVisitor visitField(int access, String n, String d, String s, Object v) {
                        c.fields.put((map == null ? n : map.fields.getOrDefault(n, n)) + desc(d), access);
                        return null;
                    }

                    @Override
                    public void visitInnerClass(String n, String outer, String inner, int access) {
                        if (n.equals(r.getClassName())) c.access = access;
                    }
                }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                game.put(c.name, c);
            }
        }
        // Fabric's names list an overriding method only where it was first declared, so pass names down.
        if (names != null) passNamesDown();
    }

    private String name(String shipped) {
        return names == null ? shipped : names.className(shipped);
    }

    private String desc(String d) {
        return names == null ? d : names.desc(d);
    }

    /** shipped name+desc -> name, for each class, including what it inherits. */
    private final Map<String, Map<String, String>> inherited = new HashMap<>();
    private final Map<String, String> shippedOf = new HashMap<>();

    private void passNamesDown() {
        names.classes.forEach((shipped, c) -> shippedOf.put(c.name, shipped));
        for (Cls c : game.values()) {
            Map<String, String> up = namesOf(c.name);
            Map<String, Integer> fixed = new HashMap<>();
            c.methods.forEach((key, access) -> {
                int open = key.indexOf('(');
                String better = up.get(key);
                fixed.put((better == null ? key.substring(0, open) : better) + key.substring(open), access);
            });
            c.methods.clear();
            c.methods.putAll(fixed);
        }
    }

    /** Keys: shipped name + readable descriptor. */
    private Map<String, String> namesOf(String cls) {
        Map<String, String> known = inherited.get(cls);
        if (known != null) return known;
        Map<String, String> out = new HashMap<>();
        Cls c = game.get(cls);
        if (c != null) {
            if (c.parent != null) out.putAll(namesOf(c.parent));
            for (String i : c.interfaces) out.putAll(namesOf(i));
            Names.Cls own = names.classes.get(shippedOf.get(cls));
            if (own != null) own.methods.forEach((k, v) -> out.put(k.substring(0, k.indexOf('(')) + desc(k.substring(k.indexOf('('))), v));
        }
        inherited.put(cls, out);
        return out;
    }

    private static boolean isGame(String owner) {
        return owner.startsWith("net/minecraft/") || owner.startsWith("com/mojang/blaze3d/") || owner.startsWith("com/mojang/math/")
                || owner.startsWith("com/mojang/realmsclient/") || !owner.contains("/");
    }

    /** Null when not found; owner "?" when the search left what is known here (Java, libraries). */
    private Member find(String owner, String key, boolean method) {
        if (owner == null) return null;
        ClassNode own = mine.get(owner);
        if (own != null) {
            if (method) {
                for (MethodNode m : own.methods) if ((m.name + m.desc).equals(key)) return new Member(owner, m.access);
            } else {
                for (org.objectweb.asm.tree.FieldNode f : own.fields) if ((f.name + f.desc).equals(key)) return new Member(owner, f.access);
            }
            return up(own.superName, own.interfaces, key, method);
        }
        Cls c = game.get(owner);
        if (c != null) {
            Integer access = (method ? c.methods : c.fields).get(key);
            if (access != null) return new Member(owner, access);
            return up(c.parent, c.interfaces, key, method);
        }
        try {
            Class<?> k = Class.forName(owner.replace('/', '.'), false, ClassLoader.getPlatformClassLoader());
            for (Class<?> x = k; x != null; x = x.getSuperclass()) {
                if (method) for (java.lang.reflect.Method m : x.getDeclaredMethods()) if ((m.getName() + Type.getMethodDescriptor(m)).equals(key)) return new Member("java", m.getModifiers());
            }
            return null;
        } catch (ClassNotFoundException e) {
            return isGame(owner) ? null : new Member("?", Opcodes.ACC_PUBLIC);
        }
    }

    private Member up(String parent, List<String> interfaces, String key, boolean method) {
        Member m = find(parent, key, method);
        for (String i : interfaces) if (m == null) m = find(i, key, method);
        return m;
    }

    private boolean isSubclass(String cls, String of) {
        for (String c = cls; c != null; ) {
            if (c.equals(of)) return true;
            ClassNode own = mine.get(c);
            c = own != null ? own.superName : game.containsKey(c) ? game.get(c).parent : null;
        }
        return false;
    }

    private void useClass(String where, String name, Deque<String> todo) {
        if (name == null) return;
        if (name.startsWith("[")) {
            Type t = Type.getType(name).getElementType();
            if (t.getSort() != Type.OBJECT) return;
            name = t.getInternalName();
        }
        if (mine.containsKey(name)) {
            todo.add(name);
        } else if (isGame(name)) {
            Cls c = game.get(name);
            if (c == null) problem(where, "no class " + name);
            else if ((c.access & Opcodes.ACC_PUBLIC) == 0 && !where.contains("/mixin/")) problem(where, "class not public: " + name);
        }
    }

    private void useMember(ClassNode in, String where, String owner, String key, boolean method, boolean construct, Deque<String> todo) {
        useClass(where, owner, todo);
        if (owner.startsWith("[") || !mine.containsKey(owner) && !game.containsKey(owner)) return;
        Member m = find(owner, key, method);
        if (m == null || construct && !m.owner.equals(owner)) {
            problem(where, "no " + (method ? "method " : "field ") + owner + "." + key);
            return;
        }
        if (!game.containsKey(m.owner)) return;
        boolean allowed = (m.access & Opcodes.ACC_PUBLIC) != 0 || (m.access & Opcodes.ACC_PROTECTED) != 0 && isSubclass(in.name, m.owner);
        if (!allowed) problem(where, "not allowed to use " + m.owner + "." + key);
    }

    private void checkClass(ClassNode n, Deque<String> todo) {
        useClass(n.name, n.superName, todo);
        for (String i : n.interfaces) useClass(n.name, i, todo);
        boolean gameChild = game.containsKey(n.superName) || mine.containsKey(n.superName) && !isSubclass(n.superName, "java/lang/Object") && isGameChild(n.superName);
        for (MethodNode m : n.methods) {
            String where = n.name + "." + m.name;
            if (GUARDED.contains(where.replace(MINE, ""))) continue;
            for (Type t : Type.getArgumentTypes(m.desc)) if (t.getSort() == Type.OBJECT && !where.contains("/mixin/")) useClass(where, t.getInternalName(), todo);
            if (gameChild && !m.name.startsWith("<") && (m.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC)) == 0
                    && up(n.superName, n.interfaces, m.name + m.desc, true) == null) {
                boolean pair = n.methods.stream().anyMatch(o -> o.name.equals(LATE_RENDER) && o.desc.equals(m.desc));
                if (!pair || n.methods.stream().noneMatch(o -> o.desc.equals(m.desc) && up(n.superName, n.interfaces, o.name + o.desc, true) != null)) {
                    problem(where + m.desc, "overrides nothing");
                }
            }
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode) {
                    MethodInsnNode x = (MethodInsnNode) i;
                    useMember(n, where, x.owner, x.name + x.desc, true, x.name.equals("<init>"), todo);
                } else if (i instanceof FieldInsnNode) {
                    FieldInsnNode x = (FieldInsnNode) i;
                    useMember(n, where, x.owner, x.name + x.desc, false, false, todo);
                } else if (i instanceof TypeInsnNode) {
                    useClass(where, ((TypeInsnNode) i).desc, todo);
                } else if (i instanceof LdcInsnNode && ((LdcInsnNode) i).cst instanceof Type) {
                    Type t = (Type) ((LdcInsnNode) i).cst;
                    if (t.getSort() == Type.OBJECT) useClass(where, t.getInternalName(), todo);
                } else if (i instanceof InvokeDynamicInsnNode) {
                    InvokeDynamicInsnNode x = (InvokeDynamicInsnNode) i;
                    for (Object a : x.bsmArgs) {
                        if (a instanceof Handle) {
                            Handle h = (Handle) a;
                            useMember(n, where, h.getOwner(), h.getName() + h.getDesc(), true, h.getName().equals("<init>"), todo);
                        }
                    }
                }
            }
        }
        if (gameChild && (n.access & Opcodes.ACC_ABSTRACT) == 0) {
            for (String c = n.superName; c != null && game.containsKey(c); c = game.get(c).parent) {
                game.get(c).methods.forEach((key, access) -> {
                    if ((access & Opcodes.ACC_ABSTRACT) == 0) return;
                    Member m = find(n.name, key, true);
                    if (m == null || (m.access & Opcodes.ACC_ABSTRACT) != 0) problem(n.name, "does not write " + key);
                });
            }
        }
    }

    private boolean isGameChild(String c) {
        while (mine.containsKey(c)) c = mine.get(c).superName;
        return game.containsKey(c);
    }

    // ---- mixins ----

    private static Object value(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i).equals(key)) return a.values.get(i + 1);
        return null;
    }

    private static List<AnnotationNode> annotations(List<AnnotationNode> a, List<AnnotationNode> b) {
        List<AnnotationNode> out = new ArrayList<>();
        if (a != null) out.addAll(a);
        if (b != null) out.addAll(b);
        return out;
    }

    @SuppressWarnings("unchecked")
    private void checkMixin(ClassNode n) {
        List<String> targets = new ArrayList<>();
        for (AnnotationNode a : annotations(n.visibleAnnotations, n.invisibleAnnotations)) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) continue;
            if (value(a, "value") != null) for (Type t : (List<Type>) value(a, "value")) targets.add(t.getInternalName());
            if (value(a, "targets") != null) for (String t : (List<String>) value(a, "targets")) targets.add(t.replace('.', '/'));
        }
        if (targets.isEmpty()) problem(n.name, "has no target");
        for (String t : targets) {
            Cls c = game.get(t);
            if (c == null) {
                problem(n.name, "target class missing: " + t);
                continue;
            }
            for (MethodNode m : n.methods) {
                for (AnnotationNode a : annotations(m.visibleAnnotations, m.invisibleAnnotations)) {
                    String kind = a.desc.substring(a.desc.lastIndexOf('/') + 1, a.desc.length() - 1);
                    String where = n.name + "." + m.name;
                    if (kind.equals("Accessor")) checkAccessor(c, where, m, (String) value(a, "value"));
                    else if (kind.equals("Invoker")) {
                        String key = value(a, "value") + m.desc;
                        if (!c.methods.containsKey(key)) problem(where, "no method " + t + "." + key);
                    } else if (value(a, "method") != null) {
                        checkInjection(c, where, m, kind, (List<String>) value(a, "method"), value(a, "at"));
                    }
                }
            }
        }
    }

    private void checkAccessor(Cls c, String where, MethodNode m, String field) {
        Type ret = Type.getReturnType(m.desc);
        String key = field + (ret == Type.VOID_TYPE ? Type.getArgumentTypes(m.desc)[0] : ret).getDescriptor();
        Integer access = c.fields.get(key);
        if (access == null) problem(where, "no field " + c.name + "." + key);
        else if (((access & Opcodes.ACC_STATIC) != 0) != ((m.access & Opcodes.ACC_STATIC) != 0)) problem(where, "static does not match " + key);
    }

    @SuppressWarnings("unchecked")
    private void checkInjection(Cls c, String where, MethodNode handler, String kind, List<String> wanted, Object at) {
        List<String> hits = new ArrayList<>();
        for (String w : wanted) {
            for (String key : c.methods.keySet()) {
                String bare = key.substring(0, key.indexOf('('));
                if (w.contains("(") ? key.equals(w) : w.endsWith("*") ? bare.equals(w.substring(0, w.length() - 1)) : bare.equals(w)) hits.add(key);
            }
        }
        if (hits.isEmpty()) {
            problem(where, "no target " + wanted + " in " + c.name);
            return;
        }
        List<AnnotationNode> ats = at instanceof List ? (List<AnnotationNode>) at : List.of((AnnotationNode) at);
        for (String hit : hits) {
            boolean isStatic = (c.methods.get(hit) & Opcodes.ACC_STATIC) != 0;
            if (isStatic && (handler.access & Opcodes.ACC_STATIC) == 0) problem(where, hit + " is static");
            if (kind.equals("Inject")) {
                String args = hit.substring(hit.indexOf('(') + 1, hit.indexOf(')'));
                String got = handler.desc.substring(1, handler.desc.indexOf(')'));
                boolean returns = !hit.endsWith(")V");
                String info = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo" + (returns ? "Returnable" : "") + ";";
                if (!got.startsWith(args + info) && !got.equals(info)) problem(where, "arguments " + got + " do not fit " + hit);
            }
            for (AnnotationNode a : ats) {
                if (!"INVOKE".equals(value(a, "value"))) continue;
                int found = calls(c, hit, (String) value(a, "target"));
                if (found == 0) problem(where, hit + " never calls " + value(a, "target"));
            }
        }
    }

    private int calls(Cls c, String method, String target) {
        ClassNode n = new ClassNode();
        new ClassReader(c.bytes).accept(n, ClassReader.SKIP_DEBUG);
        Map<String, String> known = names == null ? Map.of() : namesOf(c.name);
        int count = 0;
        for (MethodNode m : n.methods) {
            String name = names == null ? m.name : known.getOrDefault(m.name + desc(m.desc), m.name);
            if (!(name + desc(m.desc)).equals(method)) continue;
            for (AbstractInsnNode i : m.instructions) {
                if (!(i instanceof MethodInsnNode)) continue;
                MethodInsnNode x = (MethodInsnNode) i;
                String owner = name(x.owner);
                String called = names == null ? x.name : namesOf(owner).getOrDefault(x.name + desc(x.desc), x.name);
                if (("L" + owner + ";" + called + desc(x.desc)).equals(target)) count++;
            }
        }
        return count;
    }
}
