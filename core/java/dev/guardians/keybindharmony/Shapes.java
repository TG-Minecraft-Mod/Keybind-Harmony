package dev.guardians.keybindharmony;

/** Rounded boxes and colour helpers built only from filled rectangles. */
final class Shapes {
    // Corner insets for radius 6, 4 and 3.
    private static final int[] INSET_6 = {4, 2, 1, 1, 0, 0};
    private static final int[] INSET_4 = {2, 1, 1, 0};
    private static final int[] INSET_3 = {2, 1, 0};

    private Shapes() {}

    private static int[] insetsFor(int radius) {
        return radius == 6 ? INSET_6 : radius == 4 ? INSET_4 : INSET_3;
    }

    static void box(HarmonySurface g, int x1, int y1, int x2, int y2, int r, int color) {
        if ((color >>> 24) == 0 || x2 <= x1 || y2 <= y1) return;
        int[] insets = insetsFor(r);
        int rad = Math.min(insets.length, (y2 - y1) / 2);
        for (int i = 0; i < rad; i++) {
            int in = insets[i];
            if (x1 + in < x2 - in) {
                g.fill(x1 + in, y1 + i, x2 - in, y1 + i + 1, color);
                g.fill(x1 + in, y2 - 1 - i, x2 - in, y2 - i, color);
            }
        }
        if (y1 + rad < y2 - rad) g.fill(x1, y1 + rad, x2, y2 - rad, color);
    }

    /** One pixel outline matching {@link #box}. */
    static void outline(HarmonySurface g, int x1, int y1, int x2, int y2, int r, int color) {
        if ((color >>> 24) == 0 || x2 - x1 < 4 || y2 - y1 < 4) return;
        int[] insets = insetsFor(r);
        int rad = Math.min(insets.length, (y2 - y1) / 2);
        int topIn = insets[0];
        g.fill(x1 + topIn, y1, x2 - topIn, y1 + 1, color);
        g.fill(x1 + topIn, y2 - 1, x2 - topIn, y2, color);
        for (int i = 1; i < rad; i++) {
            int in = insets[i];
            int span = Math.max(1, insets[i - 1] - in);
            g.fill(x1 + in, y1 + i, x1 + in + span, y1 + i + 1, color);
            g.fill(x2 - in - span, y1 + i, x2 - in, y1 + i + 1, color);
            g.fill(x1 + in, y2 - 1 - i, x1 + in + span, y2 - i, color);
            g.fill(x2 - in - span, y2 - 1 - i, x2 - in, y2 - i, color);
        }
        if (y1 + rad < y2 - rad) {
            g.fill(x1, y1 + rad, x1 + 1, y2 - rad, color);
            g.fill(x2 - 1, y1 + rad, x2, y2 - rad, color);
        }
    }

    /** Text that is almost invisible is skipped: the game draws alpha 0-3 as fully opaque. */
    static void text(HarmonySurface g, String s, int x, int y, int color) {
        if ((color >>> 24) >= 8) g.text(s, x, y, color);
    }

    static float clamp(float v, float min, float max) {
        return v < min ? min : Math.min(v, max);
    }

    static int scaleAlpha(int argb, float factor) {
        return withAlpha(argb, ((argb >>> 24) & 0xFF) * clamp(factor, 0f, 1f));
    }

    static int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}