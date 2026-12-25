package dev.guardians.keybindharmony;

import java.util.List;

/** The list itself: size, place on the screen and drawing. */
final class HarmonyOverlay {
    private static final int CARD_RADIUS = 6;
    private static final int PILL_RADIUS = 4;
    private static final int KEYCAP_RADIUS = 3;
    private static final int PAD_X = 10;
    private static final int PAD_Y = 8;
    private static final int ROW_PAD_Y = 4;
    private static final int HEADER_GAP = 6;
    private static final int FOOTER_GAP = 5;
    private static final int MIN_WIDTH = 136;
    /** Distance to the screen edge: next to the crosshair, and when placed by hand. */
    private static final int AUTO_MARGIN = 8;
    static final int CUSTOM_MARGIN = 3;

    private static final String TITLE = "Keybinds";
    private static final String HINT = "Scroll \u00B7 Release";
    private static final String HINT_CANCEL = "Right click cancels";

    /** Where the list is and how large, in screen units. Its content is drawn at width x height, then scaled. */
    static final class Box {
        final int width;
        final int height;
        final int keyW;
        final int keyTextW;
        final String count;
        final int countW;
        final int countTextW;
        final boolean rightClickCancels;
        float x;
        float y;
        float scale;

        Box(int width, int height, int keyW, int keyTextW, String count, int countW, int countTextW,
            boolean rightClickCancels) {
            this.width = width;
            this.height = height;
            this.keyW = keyW;
            this.keyTextW = keyTextW;
            this.count = count;
            this.countW = countW;
            this.countTextW = countTextW;
            this.rightClickCancels = rightClickCancels;
        }

        float right() {
            return x + width * scale;
        }

        float bottom() {
            return y + height * scale;
        }

        boolean contains(double px, double py) {
            return px >= x && px < right() && py >= y && py < bottom();
        }
    }

    private HarmonyOverlay() {}

    /** Unscaled size of the list. */
    static Box measure(HarmonyPlatform p, HarmonyConfig config, String keyLabel, List<String> labels) {
        int fh = p.lineHeight();
        int maxLabel = 0;
        for (String s : labels) maxLabel = Math.max(maxLabel, p.textWidth(s));
        int keyTextW = p.textWidth(keyLabel);
        int keyW = Math.max(keyTextW, fh) + 10;
        String count = Integer.toString(labels.size());
        int countTextW = p.textWidth(count);
        int countW = countTextW + 8;
        int header = keyW + 8 + p.textWidth(TITLE) + 10 + countW;
        int hint = p.textWidth(HINT);
        if (config.rightClickCancels) hint = Math.max(hint, p.textWidth(HINT_CANCEL));
        int content = Math.max(MIN_WIDTH, Math.max(maxLabel + 24, Math.max(header, hint)));
        int height = PAD_Y + fh + 6 + HEADER_GAP + 1 + HEADER_GAP + labels.size() * (fh + ROW_PAD_Y * 2)
                + FOOTER_GAP + footerHeight(fh, config) + PAD_Y - 2;
        return new Box(content + PAD_X * 2, height, keyW, keyTextW, count, countW, countTextW, config.rightClickCancels);
    }

    /** Applies size and position, and keeps the whole list on the screen. */
    static Box place(Box box, HarmonyConfig config, int screenW, int screenH) {
        int margin = config.customPosition ? CUSTOM_MARGIN : AUTO_MARGIN;
        float fit = Math.min((screenW - margin * 2f) / box.width, (screenH - margin * 2f) / box.height);
        box.scale = Math.max(0.1f, Math.min(config.scale, fit));
        float w = box.width * box.scale;
        float h = box.height * box.scale;
        if (config.customPosition) {
            box.x = margin + (screenW - margin * 2 - w) * config.hudX;
            box.y = margin + (screenH - margin * 2 - h) * config.hudY;
        } else {
            float x = screenW / 2 + 18;
            if (x + w > screenW - margin) x = screenW / 2 - w - 18;
            box.x = Shapes.clamp(x, margin, Math.max(margin, screenW - margin - w));
            box.y = Shapes.clamp((screenH - h) / 2f, margin, Math.max(margin, screenH - margin - h));
        }
        // Whole pixels keep the text sharp.
        box.x = Math.round(box.x);
        box.y = Math.round(box.y);
        return box;
    }

    /** Draws the list at its box. open: 0 = just opened, 1 = fully visible. */
    static void draw(HarmonySurface g, HarmonyPlatform p, HarmonyConfig config, Box box, String keyLabel,
                     List<String> labels, int selected, float smoothSel, float open) {
        // Cubic ease-out: fades in and slides a little.
        float inv = 1.0f - Shapes.clamp(open, 0f, 1f);
        float ease = 1.0f - inv * inv * inv;
        g.push(box.x + (1.0f - ease) * -6.0f, box.y, box.scale);
        try {
            drawContent(g, p, config, box, keyLabel, labels, selected, smoothSel,
                    ease * Shapes.clamp(config.opacity, 0f, 1f));
        } finally {
            g.pop();
        }
    }

    private static void drawContent(HarmonySurface g, HarmonyPlatform p, HarmonyConfig config, Box box,
                                    String keyLabel, List<String> labels, int selected, float smoothSel, float a) {
        int width = box.width;
        int height = box.height;
        int fh = p.lineHeight();
        int rowH = fh + ROW_PAD_Y * 2;
        int keyW = box.keyW;
        int keyH = fh + 6;
        int countW = box.countW;

        int accent = Shapes.scaleAlpha(config.highlightColor, a);
        int accentSoft = Shapes.withAlpha(config.highlightColor, 0x2E * a);
        int accentBorder = Shapes.withAlpha(config.highlightColor, 0x66 * a);
        int textCol = Shapes.scaleAlpha(config.textColor, a);
        int mutedCol = Shapes.withAlpha(0x9AA4B2, 0xDC * a);
        // The shadow and rim belong to the background, so they fade with it.
        float back = a * Math.min(1f, (config.backgroundColor >>> 24) / 160f);

        Shapes.box(g, -2, 3, width + 2, height + 5, CARD_RADIUS, Shapes.withAlpha(0, 0x22 * back));
        Shapes.box(g, -1, 1, width + 1, height + 3, CARD_RADIUS, Shapes.withAlpha(0, 0x30 * back));
        Shapes.box(g, 0, 0, width, height, CARD_RADIUS, Shapes.scaleAlpha(config.backgroundColor, a));
        Shapes.outline(g, 0, 0, width, height, CARD_RADIUS, Shapes.withAlpha(0xFFFFFF, 0x28 * back));

        // Header: [key]  Keybinds  [count]
        Shapes.box(g, PAD_X, PAD_Y, PAD_X + keyW, PAD_Y + keyH, KEYCAP_RADIUS, Shapes.withAlpha(config.highlightColor, 0x26 * a));
        Shapes.outline(g, PAD_X, PAD_Y, PAD_X + keyW, PAD_Y + keyH, KEYCAP_RADIUS, accentBorder);
        Shapes.text(g, keyLabel, PAD_X + (keyW - box.keyTextW) / 2, PAD_Y + 3, accent);
        Shapes.text(g, TITLE, PAD_X + keyW + 7, PAD_Y + 3, textCol);
        int cx = width - PAD_X - countW;
        Shapes.box(g, cx, PAD_Y + 1, cx + countW, PAD_Y + keyH - 1, KEYCAP_RADIUS, Shapes.withAlpha(0xFFFFFF, 0x14 * a));
        Shapes.text(g, box.count, cx + (countW - box.countTextW) / 2, PAD_Y + 3, mutedCol);

        int divY = PAD_Y + keyH + HEADER_GAP;
        g.fill(PAD_X, divY, width - PAD_X, divY + 1, Shapes.withAlpha(0xFFFFFF, 0x1A * a));

        // Rows, with the marker gliding to the picked one
        int listY = divY + 1 + HEADER_GAP;
        int x1 = PAD_X - 2;
        int x2 = width - PAD_X + 2;
        int pillY = listY + Math.round(smoothSel * rowH);
        Shapes.box(g, x1, pillY, x2, pillY + rowH, PILL_RADIUS, accentSoft);
        Shapes.outline(g, x1, pillY, x2, pillY + rowH, PILL_RADIUS, accentBorder);
        g.fill(x1 + 2, pillY + 3, x1 + 4, pillY + rowH - 3, accent);
        for (int i = 0; i < labels.size(); i++) {
            Shapes.text(g, labels.get(i), x1 + 10, listY + i * rowH + ROW_PAD_Y, i == selected ? accent : textCol);
        }

        int footY = listY + labels.size() * rowH + FOOTER_GAP;
        Shapes.text(g, HINT, PAD_X, footY, mutedCol);
        if (config.rightClickCancels) Shapes.text(g, HINT_CANCEL, PAD_X, footY + fh + 2, mutedCol);
    }

    private static int footerHeight(int fh, HarmonyConfig config) {
        return config.rightClickCancels ? (fh + 2) * 2 : fh + 2;
    }
}