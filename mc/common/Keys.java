package dev.guardians.keybindharmony.mc;

import dev.guardians.keybindharmony.HarmonyPanel;

/** Key numbers of the game, as the settings screen knows them. Minecraft 26.3 changed all of them. */
final class Keys {
    private Keys() {}

    static int panelKey(int key) {
        return NEW_NUMBERS ? newNumbers(key) : oldNumbers(key);
    }

    private static final boolean NEW_NUMBERS = GameVersion.atLeast("26.3");

    private static int oldNumbers(int key) {
        switch (key) {
            case 256: return HarmonyPanel.KEY_ESCAPE;
            case 258: return HarmonyPanel.KEY_TAB;
            case 257:
            case 335: return HarmonyPanel.KEY_ENTER;
            case 32: return HarmonyPanel.KEY_SPACE;
            case 265: return HarmonyPanel.KEY_UP;
            case 264: return HarmonyPanel.KEY_DOWN;
            case 263: return HarmonyPanel.KEY_LEFT;
            case 262: return HarmonyPanel.KEY_RIGHT;
            default: return HarmonyPanel.KEY_OTHER;
        }
    }

    private static int newNumbers(int key) {
        switch (key) {
            case 41: return HarmonyPanel.KEY_ESCAPE;
            case 43: return HarmonyPanel.KEY_TAB;
            case 40:
            case 88: return HarmonyPanel.KEY_ENTER;
            case 44: return HarmonyPanel.KEY_SPACE;
            case 82: return HarmonyPanel.KEY_UP;
            case 81: return HarmonyPanel.KEY_DOWN;
            case 80: return HarmonyPanel.KEY_LEFT;
            case 79: return HarmonyPanel.KEY_RIGHT;
            default: return HarmonyPanel.KEY_OTHER;
        }
    }
}
