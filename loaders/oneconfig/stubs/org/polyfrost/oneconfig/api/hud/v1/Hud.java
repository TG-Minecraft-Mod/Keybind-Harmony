package org.polyfrost.oneconfig.api.hud.v1;

/** Only what Keybind Harmony uses, to compile against. Not part of the jar. */
public abstract class Hud {
    public Hud(String id, String title, Category category) {}
    public abstract boolean update();
    public boolean shouldShow() { return true; }
    public boolean multipleInstancesAllowed() { return true; }
    public boolean hasBackground() { return true; }
    public boolean hasBorder() { return true; }

    public static final class Category {
        public static Category getINFO() { return null; }
    }
}