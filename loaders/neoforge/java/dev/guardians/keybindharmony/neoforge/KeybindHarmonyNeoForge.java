package dev.guardians.keybindharmony.neoforge;

import dev.guardians.keybindharmony.KeybindHarmony;
import dev.guardians.keybindharmony.KeybindHarmonyApi;
import dev.guardians.keybindharmony.mc.McPlatform;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.function.BiFunction;
import java.util.function.Supplier;

@Mod(value = KeybindHarmony.MOD_ID, dist = Dist.CLIENT)
public final class KeybindHarmonyNeoForge {
    public KeybindHarmonyNeoForge() {
        if (!isClient()) return; // NeoForge 1.20.4 and older loads this on servers too
        McPlatform.init();
        try {
            addSettingsButton();
        } catch (ReflectiveOperationException | LinkageError e) {
            KeybindHarmony.LOGGER.warn("No settings button in the Mods list on this NeoForge version", e);
        }
    }

    private static boolean isClient() {
        try {
            Class<?> env = Class.forName("net.neoforged.fml.loading.FMLEnvironment");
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

    private static void addSettingsButton() throws ReflectiveOperationException {
        Class<?> contextClass = Class.forName("net.neoforged.fml.ModLoadingContext");
        Object context = contextClass.getMethod("get").invoke(null);
        Class<?> screens;
        Object value;
        try {
            screens = Class.forName("net.neoforged.neoforge.client.gui.IConfigScreenFactory"); // 1.20.5 and newer
            InvocationHandler open = (self, method, args) -> {
                if (method.getDeclaringClass() == Object.class) {
                    switch (method.getName()) {
                        case "equals": return self == args[0];
                        case "hashCode": return System.identityHashCode(self);
                        default: return "Keybind Harmony settings";
                    }
                }
                return KeybindHarmonyApi.createSettingsScreen(args[args.length - 1]);
            };
            value = Proxy.newProxyInstance(screens.getClassLoader(), new Class<?>[]{screens}, open);
        } catch (ClassNotFoundException e) {
            screens = Class.forName("net.neoforged.neoforge.client.ConfigScreenHandler$ConfigScreenFactory");
            BiFunction<Object, Object, Object> open = (game, parent) -> KeybindHarmonyApi.createSettingsScreen(parent);
            value = screens.getConstructor(BiFunction.class).newInstance(open);
        }
        Object extension = value;
        Supplier<Object> supplier = () -> extension;
        contextClass.getMethod("registerExtensionPoint", Class.class, Supplier.class).invoke(context, screens, supplier);
    }
}
