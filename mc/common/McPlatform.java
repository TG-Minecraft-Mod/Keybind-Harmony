package dev.guardians.keybindharmony.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guardians.keybindharmony.HarmonyPlatform;
import dev.guardians.keybindharmony.HarmonySurface;
import dev.guardians.keybindharmony.KeybindHarmony;
import dev.guardians.keybindharmony.mc.mixin.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

import java.lang.reflect.Method;
import java.nio.file.Path;

/** Minecraft 1.14.4 and newer. */
public final class McPlatform implements HarmonyPlatform {
    /** Added by Forge and NeoForge; null elsewhere. */
    private static final Method ACTIVE_NOW = find("isConflictContextAndModifierActive");
    private static final Method MODIFIER = find("getKeyModifier");

    private final Era era;

    private McPlatform(Era era) {
        this.era = era;
    }

    /** Called by the mod loader, and once more from the first tick in case it did not. */
    public static void init() {
        if (KeybindHarmony.platform() != null) return;
        String name = GameVersion.eraOf(GameVersion.running())[1];
        try {
            Era era = (Era) Class.forName(McPlatform.class.getPackage().getName() + '.' + name).getDeclaredConstructor().newInstance();
            KeybindHarmony.setPlatform(new McPlatform(era));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Keybind Harmony is missing " + name, e);
        }
    }

    public static void tick() {
        init();
        McPlatform p = (McPlatform) KeybindHarmony.platform();
        KeybindHarmony.onTick(p.era.hasScreen(Minecraft.getInstance()));
    }

    private static Method find(String name) {
        try {
            return KeyMapping.class.getMethod(name);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static Object call(Method m, Object on) {
        try {
            return m.invoke(on);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static KeyMappingAccessor access(Object action) {
        return (KeyMappingAccessor) action;
    }

    @Override
    public Path configDir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config");
    }

    @Override
    public boolean inWorld() {
        return Minecraft.getInstance().player != null;
    }

    @Override
    public int textWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    @Override
    public int lineHeight() {
        return 9;
    }

    @Override
    public Iterable<?> actions() {
        return KeyMappingAccessor.keybindHarmony$all().values();
    }

    @Override
    public Object keyOf(Object action) {
        InputConstants.Key key = access(action).keybindHarmony$key();
        return key == InputConstants.UNKNOWN ? null : key;
    }

    @Override
    public boolean usable(Object action) {
        return ACTIVE_NOW == null || (Boolean) call(ACTIVE_NOW, action);
    }

    @Override
    public boolean hasModifier(Object action) {
        return MODIFIER != null && !"NONE".equals(((Enum<?>) call(MODIFIER, action)).name());
    }

    @Override
    public String keyName(Object key) {
        return ((InputConstants.Key) key).getName();
    }

    @Override
    public String keyLabel(Object key, Object action) {
        return era.keyLabel((InputConstants.Key) key, (KeyMapping) action);
    }

    @Override
    public String actionName(Object action) {
        return ((KeyMapping) action).getName();
    }

    @Override
    public String actionLabel(Object action) {
        return I18n.get(actionName(action));
    }

    @Override
    public void setDown(Object action, boolean down) {
        try {
            ((KeyMapping) action).setDown(down); // mods may override it, for example for toggles
        } catch (NoSuchMethodError e) {
            access(action).keybindHarmony$setDown(down); // 1.14.4 has no setDown
        }
    }

    @Override
    public void click(Object action) {
        KeyMappingAccessor a = access(action);
        a.keybindHarmony$setClickCount(a.keybindHarmony$clickCount() + 1);
    }

    @Override
    public void runGlobal(Object action, Object key) {
        GlobalKeys.run(era, (KeyMapping) action, (InputConstants.Key) key);
    }

    @Override
    public HarmonySurface surface(Object graphics) {
        return era.surface(graphics);
    }

    @Override
    public Object createSettings(Object parentScreen) {
        return era.createSettings(parentScreen);
    }

    @Override
    public void closeSettings(Object parentScreen) {
        era.setScreen(Minecraft.getInstance(), parentScreen);
    }
}
