package dev.guardians.keybindharmony.mc12;

import dev.guardians.keybindharmony.HarmonyPlatform;
import dev.guardians.keybindharmony.HarmonySurface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ScreenShotHelper;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.input.Keyboard;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

/** Minecraft 1.12.2. Keys are the game's own key codes; mouse buttons are button number minus 100. */
final class Platform12 implements HarmonyPlatform {
    private static final int MOUSE = -100;
    private static final Field DOWN = ReflectionHelper.findField(KeyBinding.class, "pressed", "field_74513_e");
    private static final Field CLICKS = ReflectionHelper.findField(KeyBinding.class, "pressTime", "field_151474_i");
    /** Added to KeyBinding by Forge. */
    private static final Method CONTEXT = added("getKeyConflictContext");
    private static final Method MODIFIER = added("getKeyModifier");

    private static Minecraft mc() {
        return Minecraft.getMinecraft();
    }

    private static Method added(String name) {
        try {
            return KeyBinding.class.getMethod(name);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object call(Method m, Object on) {
        try {
            return m.invoke(on);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public Path configDir() {
        return mc().gameDir.toPath().resolve("config");
    }

    @Override
    public boolean inWorld() {
        return mc().player != null;
    }

    @Override
    public int textWidth(String text) {
        return mc().fontRenderer.getStringWidth(text);
    }

    @Override
    public int lineHeight() {
        return 9;
    }

    @Override
    public Iterable<?> actions() {
        return Arrays.asList(mc().gameSettings.keyBindings);
    }

    @Override
    public Object keyOf(Object action) {
        int code = ((KeyBinding) action).getKeyCode();
        return code == 0 ? null : code;
    }

    @Override
    public boolean usable(Object action) {
        IKeyConflictContext context = (IKeyConflictContext) call(CONTEXT, action);
        return context.isActive() && ((KeyModifier) call(MODIFIER, action)).isActive(context);
    }

    @Override
    public boolean hasModifier(Object action) {
        return call(MODIFIER, action) != KeyModifier.NONE;
    }

    @Override
    public String keyName(Object key) {
        int code = (Integer) key;
        switch (code - MOUSE) {
            case 0: return "key.mouse.left";
            case 1: return "key.mouse.right";
            case 2: return "key.mouse.middle";
            default:
        }
        if (code < 0) return "key.mouse." + (code - MOUSE + 1);
        switch (code) {
            case Keyboard.KEY_LSHIFT: return "key.keyboard.left.shift";
            case Keyboard.KEY_RSHIFT: return "key.keyboard.right.shift";
            case Keyboard.KEY_LCONTROL: return "key.keyboard.left.control";
            case Keyboard.KEY_RCONTROL: return "key.keyboard.right.control";
            case Keyboard.KEY_LMENU: return "key.keyboard.left.alt";
            case Keyboard.KEY_RMENU: return "key.keyboard.right.alt";
            default:
        }
        String name = code < Keyboard.KEYBOARD_SIZE ? Keyboard.getKeyName(code) : null;
        return "key.keyboard." + (name == null ? String.valueOf(code) : name.toLowerCase(Locale.ROOT));
    }

    @Override
    public String keyLabel(Object key, Object action) {
        return GameSettings.getKeyDisplayString((Integer) key);
    }

    @Override
    public String actionName(Object action) {
        return ((KeyBinding) action).getKeyDescription();
    }

    @Override
    public String actionLabel(Object action) {
        return I18n.format(actionName(action));
    }

    @Override
    public void setDown(Object action, boolean down) {
        try {
            DOWN.setBoolean(action, down);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void click(Object action) {
        try {
            CLICKS.setInt(action, CLICKS.getInt(action) + 1);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void runGlobal(Object action, Object key) {
        Minecraft mc = mc();
        if ("key.fullscreen".equals(actionName(action))) {
            mc.toggleFullscreen();
        } else {
            mc.ingameGUI.getChatGUI().printChatMessage(ScreenShotHelper.saveScreenshot(mc.gameDir, mc.displayWidth, mc.displayHeight, mc.getFramebuffer()));
        }
    }

    @Override
    public HarmonySurface surface(Object graphics) {
        return new Surface12();
    }

    @Override
    public Object createSettings(Object parentScreen) {
        return new Settings12(parentScreen);
    }

    @Override
    public void closeSettings(Object parentScreen) {
        mc().displayGuiScreen((GuiScreen) parentScreen);
    }
}
