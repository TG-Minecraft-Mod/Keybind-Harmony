package dev.guardians.keybindharmony.forge;

import dev.guardians.keybindharmony.KeybindHarmony;
import dev.guardians.keybindharmony.KeybindHarmonyApi;
import dev.guardians.keybindharmony.mc.McPlatform;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.lang.reflect.Method;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

@Mod(KeybindHarmony.MOD_ID)
public final class KeybindHarmonyForge {
    /** Where each Forge version keeps the settings button: 1.19+, 1.18, 1.17. */
    private static final String[] BUTTONS = {
            "net.minecraftforge.client.ConfigScreenHandler$ConfigScreenFactory",
            "net.minecraftforge.client.ConfigGuiHandler$ConfigGuiFactory",
            "net.minecraftforge.fmlclient.ConfigGuiHandler$ConfigGuiFactory",
    };

    private final Object context;

    /** Newer Forge hands its context over. */
    public KeybindHarmonyForge(FMLJavaModLoadingContext context) {
        this((Object) context);
    }

    /** Forge for Minecraft 1.21 and older. */
    public KeybindHarmonyForge() throws ReflectiveOperationException {
        this(Class.forName("net.minecraftforge.fml.ModLoadingContext").getMethod("get").invoke(null));
    }

    private KeybindHarmonyForge(Object context) {
        this.context = context;
        try {
            worksOnAnyServer();
        } catch (ReflectiveOperationException | LinkageError e) {
            KeybindHarmony.LOGGER.debug("Server list check left as it is", e);
        }
        if (!isClient()) return;
        McPlatform.init();
        try {
            addSettingsButton();
        } catch (ReflectiveOperationException | LinkageError e) {
            KeybindHarmony.LOGGER.warn("No settings button in the Mods list on this Forge version", e);
        }
    }

    private static boolean isClient() {
        try {
            Class<?> env = Class.forName("net.minecraftforge.fml.loading.FMLEnvironment");
            Object dist;
            try {
                dist = env.getMethod("getDist").invoke(null);
            } catch (NoSuchMethodException e) {
                dist = env.getField("dist").get(null);
            }
            return "CLIENT".equals(((Enum<?>) dist).name());
        } catch (ReflectiveOperationException e) {
            return true;
        }
    }

    private void addSettingsButton() throws ReflectiveOperationException {
        BiFunction<Object, Object, Object> open = (game, parent) -> KeybindHarmonyApi.createSettingsScreen(parent);
        for (String name : BUTTONS) {
            Class<?> type = find(name);
            if (type == null) continue;
            Object factory = type.getConstructor(BiFunction.class).newInstance(open);
            register(type, () -> factory);
            return;
        }
        register(oldPoint("CONFIGGUIFACTORY"), () -> open); // 1.15 and 1.16
    }

    /** Client-only mod: servers without it must not get a red cross in the server list. */
    private void worksOnAnyServer() throws ReflectiveOperationException {
        Supplier<String> version = () -> "ANY";
        BiPredicate<String, Boolean> accept = (remote, fromServer) -> true;
        Class<?> test = find("net.minecraftforge.fml.IExtensionPoint$DisplayTest");
        if (test != null) {
            Object value = test.getConstructor(Supplier.class, BiPredicate.class).newInstance(version, accept);
            register(test, () -> value);
        } else if (find("net.minecraftforge.fml.ExtensionPoint") != null) {
            Object pair = Class.forName("org.apache.commons.lang3.tuple.Pair").getMethod("of", Object.class, Object.class)
                    .invoke(null, version, accept);
            register(oldPoint("DISPLAYTEST"), () -> pair);
        }
    }

    private static Object oldPoint(String name) throws ReflectiveOperationException {
        return Class.forName("net.minecraftforge.fml.ExtensionPoint").getField(name).get(null);
    }

    private static Class<?> find(String name) {
        try {
            return Class.forName(name, false, KeybindHarmonyForge.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    private void register(Object point, Supplier<?> value) throws ReflectiveOperationException {
        for (Method m : context.getClass().getMethods()) {
            if (m.getName().equals("registerExtensionPoint") && m.getParameterCount() == 2 && m.getParameterTypes()[1] == Supplier.class) {
                m.invoke(context, point, value);
                return;
            }
        }
        throw new NoSuchMethodException("registerExtensionPoint");
    }
}
