package dev.guardians.keybindharmony;

/** Minimal drawing surface, so the list and the settings screen look the same on every Minecraft version. */
public interface HarmonySurface {
    int width();

    int height();

    void fill(int x1, int y1, int x2, int y2, int argb);

    void text(String text, int x, int y, int argb);

    /** Moves the origin to (x, y) and scales everything drawn until {@link #pop()}. */
    void push(float x, float y, float scale);

    void pop();
}