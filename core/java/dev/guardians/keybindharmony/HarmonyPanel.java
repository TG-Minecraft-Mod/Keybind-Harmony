package dev.guardians.keybindharmony;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * The settings screen, drawn only with {@link HarmonySurface} so it is the same on every Minecraft version.
 * A thin Screen class per version passes size, mouse and keys on to it.
 */
public final class HarmonyPanel {
    /** Keys, independent of the numbers each Minecraft version uses. */
    public static final int KEY_OTHER = 0, KEY_ESCAPE = 1, KEY_TAB = 2, KEY_ENTER = 3, KEY_SPACE = 4,
            KEY_UP = 5, KEY_DOWN = 6, KEY_LEFT = 7, KEY_RIGHT = 8;

    private enum View { MAIN, MOVE, KEYS }

    private static final int PANEL_W = 308;
    private static final int PAD = 10;
    private static final int COL_W = 140;
    private static final int COL_GAP = 8;
    private static final int ROW_H = 20;
    private static final int ROW_GAP = 3;
    private static final int LOOK_Y = 26;
    private static final int SIMPLE_H = 161;
    private static final int ADVANCED_H = 230;
    private static final int HANDLE = 10;
    private static final int SNAP = 5;

    private static final int PANEL_BG = 0xF2141820;
    private static final int TEXT = 0xFFE6ECF5;
    private static final int MUTED = 0xFFA9B3C1;
    private static final int GREEN = 0xFF7CE38B;

    private static final int[] COLORS = {0xFFD24A, 0xE6ECF5, 0x7CE38B, 0x5FD3F3, 0xB79CFF, 0xFF8FC7};
    private static final String[] COLOR_NAMES = {"Amber", "White", "Green", "Blue", "Purple", "Pink"};

    private final HarmonyPlatform p = KeybindHarmony.platform();
    private final Object parentScreen;
    private final List<Widget> widgets = new ArrayList<>();
    private View view = View.MAIN;
    private int width;
    private int height;
    private int panelX;
    private int panelY;
    private int panelH;
    private int keysY;
    private int hintY;
    private double mouseX = -1;
    private double mouseY = -1;
    /** Index of the widget picked with the keyboard, or -1 while the mouse is used. */
    private int focus = -1;
    private Widget dragging;
    private boolean confirmReset;
    private boolean closed;

    // Move view
    private HarmonyOverlay.Box box;
    private boolean movingBox;
    private boolean resizingBox;
    private double grabX;
    private double grabY;
    private boolean snappedX;
    private boolean snappedY;

    // Keys view
    private List<Object> sharedKeys = new ArrayList<>();
    private int page;
    private int pages = 1;

    public HarmonyPanel(Object parentScreen) {
        this.parentScreen = parentScreen;
        KeybindHarmony.reloadConfig();
        KeybindHarmony.Example.refresh();
    }

    // ---- called by the Screen classes ----

    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
        rebuild();
    }

    public void render(HarmonySurface g, double mouseX, double mouseY) {
        if (g.width() != width || g.height() != height) resize(g.width(), g.height());
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        g.fill(0, 0, width, height, p.inWorld() ? view == View.MOVE ? 0x66000000 : 0x99000000 : 0xFF0E1117);
        if (view == View.MOVE) renderMove(g);
        else if (peeking()) renderPeek(g);
        else renderPanel(g);
    }

    /** button: 0 = left, 1 = right. */
    public boolean mouseClicked(double x, double y, int button) {
        mouseX = x;
        mouseY = y;
        focus = -1;
        if (button != 0) return false;
        Widget hit = widgetAt(x, y);
        if (hit == null || !hit.reset) confirmReset = false;
        if (hit != null) {
            hit.press(x);
            if (hit.slider) dragging = hit;
            return true;
        }
        if (view == View.MOVE) {
            placeBox();
            if (onHandle(x, y)) {
                resizingBox = true;
            } else if (box.contains(x, y)) {
                movingBox = true;
                grabX = x - box.x;
                grabY = y - box.y;
            }
            return movingBox || resizingBox;
        }
        return false;
    }

    public boolean mouseDragged(double x, double y) {
        mouseX = x;
        mouseY = y;
        if (dragging != null) dragging.press(x);
        else if (movingBox) moveBoxTo((float) (x - grabX), (float) (y - grabY), true);
        else if (resizingBox) resizeBoxTo(x, y);
        else return false;
        return true;
    }

    public boolean mouseReleased() {
        boolean active = dragging != null || movingBox || resizingBox;
        dragging = null;
        movingBox = false;
        resizingBox = false;
        snappedX = false;
        snappedY = false;
        if (active) KeybindHarmony.saveConfig();
        return active;
    }

    public boolean mouseScrolled(double x, double y, double amount) {
        if (amount == 0) return false;
        int step = amount > 0 ? 1 : -1;
        if (view == View.MOVE) {
            setSizeStep(sizeStep() + step);
        } else if (view == View.KEYS) {
            turnPage(-step);
        } else {
            Widget hit = widgetAt(x, y);
            if (hit == null || !hit.slider) return false;
            hit.adjust(step);
        }
        return true;
    }

    /** Returns true when the key was used. */
    public boolean keyPressed(int key, boolean shift) {
        if (key == KEY_ESCAPE) {
            if (view == View.MAIN) close();
            else show(View.MAIN);
            return true;
        }
        if (view == View.MOVE && (key == KEY_LEFT || key == KEY_RIGHT || key == KEY_UP || key == KEY_DOWN)) {
            int step = shift ? 10 : 1;
            placeBox();
            moveBoxTo(box.x + (key == KEY_LEFT ? -step : key == KEY_RIGHT ? step : 0),
                    box.y + (key == KEY_UP ? -step : key == KEY_DOWN ? step : 0), false);
            return true;
        }
        if (key == KEY_TAB || key == KEY_UP || key == KEY_DOWN) {
            boolean back = key == KEY_UP || key == KEY_TAB && shift;
            int n = widgets.size();
            focus = n == 0 ? -1 : focus < 0 ? (back ? n - 1 : 0) : (focus + (back ? n - 1 : 1)) % n;
            confirmReset = false;
            return true;
        }
        Widget w = focus >= 0 && focus < widgets.size() ? widgets.get(focus) : null;
        if (w == null) return false;
        if (key == KEY_ENTER || key == KEY_SPACE) {
            if (!w.slider) w.press(w.x);
            return true;
        }
        if (key == KEY_LEFT || key == KEY_RIGHT) {
            if (w.slider) {
                w.adjust(key == KEY_RIGHT ? 1 : -1);
            } else {
                int n = widgets.size();
                focus = (focus + (key == KEY_RIGHT ? 1 : n - 1)) % n;
            }
            return true;
        }
        return false;
    }

    /** The screen went away, by whatever route. */
    public void onClosed() {
        if (closed) return;
        closed = true;
        KeybindHarmony.saveConfig();
    }

    private void close() {
        onClosed();
        p.closeSettings(parentScreen);
    }

    // ---- layout ----

    private static HarmonyConfig config() {
        return KeybindHarmony.config();
    }

    private void show(View next) {
        KeybindHarmony.saveConfig();
        view = next;
        focus = -1;
        confirmReset = false;
        if (next == View.KEYS) {
            sharedKeys = KeybindHarmony.sharedKeys();
            page = 0;
        }
        rebuild();
    }

    private void rebuild() {
        int keep = focus;
        dragging = null;
        widgets.clear();
        if (view == View.MAIN) buildMain();
        else if (view == View.KEYS) buildKeys();
        else buildMove();
        focus = Math.min(keep, widgets.size() - 1);
    }

    /** Space right of the panel for the example, when the window is wide enough. */
    private boolean roomBeside() {
        HarmonyOverlay.Box b = KeybindHarmony.currentBox();
        return width >= PANEL_W + b.width + 48;
    }

    private void buildMain() {
        boolean advanced = config().advancedSettings;
        panelH = advanced ? ADVANCED_H : SIMPLE_H;
        panelX = roomBeside() ? Math.max(12, (width - PANEL_W - KeybindHarmony.currentBox().width - 24) / 2) : (width - PANEL_W) / 2;
        panelY = Math.max(0, (height - ADVANCED_H) / 2); // same for both, so the switch stays under the mouse
        int left = panelX + PAD;
        int right = left + COL_W + COL_GAP;
        int edge = panelX + PANEL_W - PAD;
        mode(edge - 116, 50, "Simple", "The basics.", false);
        mode(edge - 64, 64, "Advanced", "Every setting.", true);

        int y = panelY + LOOK_Y + 11;
        button(left, y, COL_W, "Move and resize", "Drag the list to where you want it.", () -> show(View.MOVE));
        swatches(right, y, "Highlight", false, () -> config().highlightColor, v -> config().highlightColor = v);
        y += ROW_H + ROW_GAP;
        slider(left, y, "Size", "How large the list is.", 10, 40, 5, this::sizeStep, this::setSizeStep);
        slider(right, y, "Opacity", "Lower: the whole list is more see-through.", 4, 20, 5,
                () -> Math.round(config().opacity * 20), v -> config().opacity = v / 20f);
        if (advanced) {
            y += ROW_H + ROW_GAP;
            slider(left, y, "Background", "Lower: only the background is more see-through.", 0, 20, 5,
                    () -> Math.round((config().backgroundColor >>> 24) / 255f * 20),
                    v -> config().backgroundColor = Shapes.withAlpha(config().backgroundColor, v / 20f * 255));
            swatches(right, y, "Text", true, () -> config().textColor, v -> config().textColor = v);
        }

        keysY = y + ROW_H + 5;
        y = keysY + 11;
        toggle(left, y, "Show the list", "Off: the mod does nothing.",
                () -> config().enabled, v -> config().enabled = v);
        toggle(right, y, "Right click cancels", "Right click closes the list and runs nothing.",
                () -> config().rightClickCancels, v -> config().rightClickCancels = v);
        if (advanced) {
            y += ROW_H + ROW_GAP;
            toggle(left, y, "Tap runs last pick", "Tap the key without scrolling to repeat your last pick.",
                    () -> config().tapRunsLastPick, v -> config().tapRunsLastPick = v);
            toggle(right, y, "Reverse scroll", "Scroll up to go down the list.",
                    () -> config().invertScroll, v -> config().invertScroll = v);
            y += ROW_H + ROW_GAP;
            button(left, y, COL_W, "Choose keys", "Pick which keys open the list.", () -> show(View.KEYS));
            Widget reset = button(right, y, COL_W, "Reset all", "Sets everything back to how it was at first.", () -> {
                if (confirmReset) {
                    KeybindHarmony.resetConfig();
                    config().advancedSettings = true; // stay on this page
                    KeybindHarmony.saveConfig();
                }
                confirmReset = !confirmReset;
            });
            reset.reset = true;
        }
        hintY = y + ROW_H + 5;
        button(panelX + (PANEL_W - COL_W) / 2, panelY + panelH - 9 - ROW_H, COL_W, "Done", "Saves and goes back.", this::close).primary = true;
    }

    private void mode(int x, int w, String label, String hint, boolean advanced) {
        Widget widget = button(x, panelY + 5, w, label, hint, () -> {
            config().advancedSettings = advanced;
            KeybindHarmony.saveConfig();
            rebuild();
        });
        widget.h = 16;
        widget.tab = () -> config().advancedSettings == advanced;
    }

    private void swatches(int x, int y, String what, boolean letters, IntSupplier value, IntConsumer set) {
        for (int i = 0; i < COLORS.length; i++) {
            int color = 0xFF000000 | COLORS[i];
            Widget w = button(x + i * 24, y, 20, letters ? "Aa" : "", what + " colour: " + COLOR_NAMES[i], () -> {
                set.accept(color);
                KeybindHarmony.saveConfig();
            });
            w.swatch = color;
            w.value = value;
        }
    }
    private void buildKeys() {
        panelH = ADVANCED_H;
        panelX = (width - PANEL_W) / 2;
        panelY = Math.max(0, (height - panelH) / 2);
        int left = panelX + PAD;
        int inner = PANEL_W - PAD * 2;
        int perPage = 6;
        pages = Math.max(1, (sharedKeys.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));
        int y = panelY + 42;
        for (int i = page * perPage; i < Math.min(sharedKeys.size(), (page + 1) * perPage); i++) {
            Object key = sharedKeys.get(i);
            String name = p.keyName(key);
            List<Object> found = KeybindHarmony.boundTo(key);
            StringBuilder names = new StringBuilder();
            for (Object action : found) names.append(names.length() == 0 ? "" : ", ").append(p.actionLabel(action));
            Widget w = toggle(left, y, names.toString(), "", () -> !config().ignoredKeys.contains(name), on -> {
                if (on) config().ignoredKeys.remove(name);
                else config().ignoredKeys.add(name);
            });
            w.w = inner;
            w.keycap = p.keyLabel(key, found.get(0));
            y += ROW_H + ROW_GAP;
        }
        y = panelY + panelH - PAD - ROW_H;
        if (pages > 1) {
            button(left, y, 68, "Previous", "", () -> turnPage(-1));
            button(left + 72, y, 68, "Next", "", () -> turnPage(1));
        }
        button(left + COL_W + COL_GAP, y, COL_W, "Back", "", () -> show(View.MAIN)).primary = true;
    }

    private void turnPage(int by) {
        int next = Math.max(0, Math.min(pages - 1, page + by));
        if (next == page) return;
        page = next;
        rebuild();
    }

    private void buildMove() {
        button(0, 0, 100, "Put back", "", () -> {
            config().customPosition = false;
            config().scale = 1f;
            KeybindHarmony.saveConfig();
        });
        button(0, 0, 100, "Done", "", () -> show(View.MAIN)).primary = true;
        layoutMoveBar();
    }

    /** The bar sits at the top and moves to the bottom when the list is under it. */
    private void layoutMoveBar() {
        placeBox();
        int w = Math.min(228, width - 8);
        int x = (width - w) / 2;
        int h = 48;
        int top = 6;
        boolean covered = box.y < top + h + 4 && box.right() > x - 4 && box.x < x + w + 4;
        boolean fitsBelow = box.bottom() < height - top - h - 4;
        panelX = x;
        panelY = covered && fitsBelow ? height - h - top : top;
        panelH = h;
        for (int i = 0; i < 2; i++) {
            Widget b = widgets.get(i);
            b.x = x + w / 2 + (i == 0 ? -104 : 4);
            b.y = panelY + 22;
        }
    }

    // ---- moving and resizing the list ----

    private void placeBox() {
        box = HarmonyOverlay.place(KeybindHarmony.currentBox(), config(), width, height);
    }

    private boolean onHandle(double x, double y) {
        return Math.abs(x - box.right()) <= HANDLE && Math.abs(y - box.bottom()) <= HANDLE;
    }

    private void moveBoxTo(float x, float y, boolean snap) {
        HarmonyConfig c = config();
        int m = HarmonyOverlay.CUSTOM_MARGIN;
        float w = box.width * box.scale;
        float h = box.height * box.scale;
        float freeX = width - m * 2 - w;
        float freeY = height - m * 2 - h;
        c.customPosition = true;
        c.hudX = freeX <= 0 ? 0.5f : Shapes.clamp((x - m) / freeX, 0f, 1f);
        c.hudY = freeY <= 0 ? 0.5f : Shapes.clamp((y - m) / freeY, 0f, 1f);
        snappedX = snap && Math.abs(x + w / 2 - width / 2f) <= SNAP;
        snappedY = snap && Math.abs(y + h / 2 - height / 2f) <= SNAP;
        if (snappedX) c.hudX = 0.5f;
        if (snappedY) c.hudY = 0.5f;
        placeBox();
    }

    private void resizeBoxTo(double x, double y) {
        float left = box.x;
        float top = box.y;
        float wanted = (float) ((x - left) / box.width);
        if (config().customPosition) wanted = Math.max(wanted, (float) ((y - top) / box.height));
        setSizeStep(Math.round(wanted * 20));
        placeBox();
        if (config().customPosition) moveBoxTo(left, top, false); // the top left corner stays where it is
    }

    private int sizeStep() {
        return Math.round(config().scale * 20);
    }

    private void setSizeStep(int step) {
        config().scale = Shapes.clamp(step / 20f, HarmonyConfig.MIN_SCALE, HarmonyConfig.MAX_SCALE);
    }

    // ---- drawing ----

    private void drawExample(HarmonySurface g, HarmonyOverlay.Box b) {
        KeybindHarmony.Example e = KeybindHarmony.Example.get();
        HarmonyOverlay.draw(g, p, config(), b, e.keyLabel, e.labels, 0, 0f, 1f);
    }

    /** While a look slider is dragged and the example does not fit beside the panel, only the slider and the list show. */
    private boolean peeking() {
        if (view != View.MAIN || dragging == null) return false;
        return !roomBeside() || KeybindHarmony.currentBox().width * config().scale > width - panelX - PANEL_W - 24;
    }

    private void renderPeek(HarmonySurface g) {
        placeBox();
        drawExample(g, box);
        Widget w = dragging;
        Shapes.box(g, w.x - 4, w.y - 4, w.x + w.w + 4, w.y + w.h + 4, 6, PANEL_BG);
        w.draw(g, true, false);
    }

    private void renderPanel(HarmonySurface g) {
        if (view == View.MAIN && roomBeside()) {
            HarmonyOverlay.Box b = KeybindHarmony.currentBox();
            int from = panelX + PANEL_W + 12;
            int room = width - from - 12;
            b.scale = Math.min(config().scale, Math.min(room / (float) b.width, (height - 16) / (float) b.height));
            b.x = config().scale > 1.05f ? from + (room - b.width * b.scale) / 2 : from + 12;
            b.y = Math.round((height - b.height * b.scale) / 2);
            drawExample(g, b);
        }
        Shapes.box(g, panelX, panelY, panelX + PANEL_W, panelY + panelH, 6, PANEL_BG);
        Shapes.outline(g, panelX, panelY, panelX + PANEL_W, panelY + panelH, 6, 0x30FFFFFF);
        int left = panelX + PAD;
        if (view == View.MAIN) {
            Shapes.text(g, "Keybind Harmony", left, panelY + 9, TEXT);
            Shapes.text(g, "Look", left, panelY + LOOK_Y, MUTED);
            Shapes.text(g, "Keys", left, keysY, MUTED);
        } else {
            Shapes.text(g, "Choose keys", left, panelY + 9, TEXT);
            if (pages > 1) {
                String count = "Page " + (page + 1) + " of " + pages;
                Shapes.text(g, count, panelX + PANEL_W - PAD - p.textWidth(count), panelY + 9, MUTED);
            }
            if (sharedKeys.isEmpty()) {
                Shapes.text(g, "No key has two actions yet.", left, panelY + 46, TEXT);
                Shapes.text(g, "Give two actions the same key in Controls,", left, panelY + 64, MUTED);
                Shapes.text(g, "then come back here.", left, panelY + 76, MUTED);
            } else {
                Shapes.text(g, "On: holding the key opens the list.", left, panelY + 25, MUTED);
            }
        }
        Widget hovered = widgetAt(mouseX, mouseY);
        String hint = "";
        for (int i = 0; i < widgets.size(); i++) {
            Widget w = widgets.get(i);
            boolean focused = i == focus;
            w.draw(g, w == hovered || w == dragging, focused);
            if (focused || focus < 0 && w == hovered) hint = w.hint;
        }
        if (view == View.MAIN) Shapes.text(g, hint, left, hintY, MUTED);
    }

    private void renderMove(HarmonySurface g) {
        placeBox();
        if (!movingBox && !resizingBox) layoutMoveBar();
        if (snappedX) g.fill(width / 2, 0, width / 2 + 1, height, 0x99FFFFFF);
        if (snappedY) g.fill(0, height / 2, width, height / 2 + 1, 0x99FFFFFF);
        drawExample(g, box);
        int x1 = (int) box.x - 2;
        int y1 = (int) box.y - 2;
        int x2 = Math.round(box.right()) + 2;
        int y2 = Math.round(box.bottom()) + 2;
        boolean handle = resizingBox || !movingBox && onHandle(mouseX, mouseY);
        int line = movingBox || handle || box.contains(mouseX, mouseY) ? 0xFFFFFFFF : 0xB0FFFFFF;
        g.fill(x1, y1, x2, y1 + 1, line);
        g.fill(x1, y2 - 1, x2, y2, line);
        g.fill(x1, y1, x1 + 1, y2, line);
        g.fill(x2 - 1, y1, x2, y2, line);
        int s = handle ? 5 : 4;
        g.fill(x2 - s - 1, y2 - s - 1, x2 + s - 1, y2 + s - 1, 0xFF000000);
        g.fill(x2 - s, y2 - s, x2 + s - 2, y2 + s - 2, 0xFFFFFFFF);
        if (movingBox || resizingBox) return; // nothing in the way while dragging
        int w = Math.min(228, width - 8);
        Shapes.box(g, panelX, panelY, panelX + w, panelY + panelH, 6, PANEL_BG);
        Shapes.outline(g, panelX, panelY, panelX + w, panelY + panelH, 6, 0x30FFFFFF);
        String help = "Drag to move, scroll to resize: " + percent(sizeStep() * 5);
        Shapes.text(g, help, panelX + (w - p.textWidth(help)) / 2, panelY + 8, TEXT);
        Widget hovered = widgetAt(mouseX, mouseY);
        for (int i = 0; i < widgets.size(); i++) widgets.get(i).draw(g, widgets.get(i) == hovered, i == focus);
    }

    private static String percent(int value) {
        return String.format(Locale.ROOT, "%d%%", value);
    }

    private String fit(String s, int max) {
        if (p.textWidth(s) <= max) return s;
        if (p.textWidth("...") > max) return "";
        int lo = 0, hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (p.textWidth(s.substring(0, mid) + "...") <= max) lo = mid;
            else hi = mid - 1;
        }
        return s.substring(0, lo).trim() + "...";
    }

    // ---- widgets ----

    private Widget widgetAt(double x, double y) {
        for (Widget w : widgets) {
            if (x >= w.x && x < w.x + w.w && y >= w.y && y < w.y + w.h) return w;
        }
        return null;
    }

    private Widget add(int x, int y, int w, String hint, Consumer<Double> onPress) {
        Widget widget = new Widget(x, y, w, hint, onPress);
        widgets.add(widget);
        return widget;
    }

    private Widget button(int x, int y, int w, String label, String hint, Runnable run) {
        Widget widget = add(x, y, w, hint, at -> run.run());
        widget.label = label;
        return widget;
    }

    private Widget toggle(int x, int y, String label, String hint, BooleanSupplier value, Consumer<Boolean> set) {
        Widget widget = add(x, y, COL_W, hint, at -> {
            set.accept(!value.getAsBoolean());
            KeybindHarmony.saveConfig();
        });
        widget.label = label;
        widget.on = value;
        return widget;
    }

    private void slider(int x, int y, String label, String hint, int min, int max, int unit, IntSupplier value, IntConsumer set) {
        Widget widget = add(x, y, COL_W, hint, null);
        widget.label = label;
        widget.slider = true;
        widget.min = min;
        widget.max = max;
        widget.unit = unit;
        widget.value = value;
        widget.set = set;
    }

    private final class Widget {
        int x;
        int y;
        int w;
        int h = ROW_H;
        final String hint;
        final Consumer<Double> onPress;
        String label = "";
        String keycap;
        boolean primary;
        boolean reset;
        int swatch;
        BooleanSupplier on;
        BooleanSupplier tab;
        boolean slider;
        int min;
        int max;
        int unit;
        IntSupplier value;
        IntConsumer set;

        Widget(int x, int y, int w, String hint, Consumer<Double> onPress) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.hint = hint;
            this.onPress = onPress;
        }

        void press(double at) {
            if (slider) {
                float share = Shapes.clamp((float) ((at - x - 4) / (w - 8)), 0f, 1f);
                set.accept(min + Math.round(share * (max - min)));
            } else {
                onPress.accept(at);
            }
        }

        void adjust(int by) {
            set.accept(Math.max(min, Math.min(max, value.getAsInt() + by)));
            KeybindHarmony.saveConfig();
        }

        void draw(HarmonySurface g, boolean hover, boolean focused) {
            int accent = 0xFF000000 | config().highlightColor;
            int ty = y + (h - p.lineHeight()) / 2 + 1;
            if (swatch != 0) {
                boolean picked = (0xFF000000 | value.getAsInt()) == swatch;
                if (label.isEmpty()) {
                    Shapes.box(g, x + 3, y + 3, x + w - 3, y + h - 3, 4, swatch);
                    if (picked) g.fill(x + w / 2 - 2, y + h / 2 - 2, x + w / 2 + 2, y + h / 2 + 2, 0xFF141820);
                } else {
                    Shapes.text(g, label, x + (w - p.textWidth(label)) / 2, ty, swatch);
                }
                if (picked || hover) Shapes.outline(g, x, y, x + w, y + h, 4, picked ? 0xFFFFFFFF : 0x80FFFFFF);
            } else if (slider) {
                int now = Math.max(min, Math.min(max, value.getAsInt()));
                Shapes.box(g, x, y, x + w, y + h, 4, hover ? 0x2AFFFFFF : 0x18FFFFFF);
                int knob = x + 4 + Math.round((w - 8) * (now - min) / (float) (max - min));
                g.fill(x + 4, y + h - 4, x + w - 4, y + h - 2, 0x40FFFFFF);
                g.fill(x + 4, y + h - 4, knob, y + h - 2, accent);
                g.fill(knob - 2, y + h - 7, knob + 2, y + h - 1, 0xFFFFFFFF);
                Shapes.text(g, label, x + 6, y + 3, TEXT);
                String v = percent(now * unit);
                Shapes.text(g, v, x + w - 6 - p.textWidth(v), y + 3, accent);
            } else if (tab != null) {
                boolean picked = tab.getAsBoolean();
                if (picked || hover) Shapes.box(g, x, y, x + w, y + h, 4, picked ? 0x2EFFFFFF : 0x14FFFFFF);
                if (picked) g.fill(x + 6, y + h - 2, x + w - 6, y + h - 1, accent);
                Shapes.text(g, label, x + (w - p.textWidth(label)) / 2, ty - 1, picked ? TEXT : MUTED);
            } else if (on != null) {
                boolean state = on.getAsBoolean();
                Shapes.box(g, x, y, x + w, y + h, 4, hover ? 0x20FFFFFF : 0x0CFFFFFF);
                int tx = x + 6;
                if (keycap != null) {
                    int kw = Math.max(p.textWidth(keycap), p.lineHeight()) + 8;
                    Shapes.box(g, x + 4, y + 3, x + 4 + kw, y + h - 3, 3, Shapes.withAlpha(accent, 0x26));
                    Shapes.outline(g, x + 4, y + 3, x + 4 + kw, y + h - 3, 3, Shapes.withAlpha(accent, 0x66));
                    Shapes.text(g, keycap, x + 4 + (kw - p.textWidth(keycap)) / 2, ty, accent);
                    tx = x + 4 + kw + 6;
                }
                int pw = 26;
                int px = x + w - pw - 3;
                Shapes.text(g, fit(label, px - tx - 4), tx, ty, TEXT);
                String word = state ? "On" : "Off";
                if (state) Shapes.box(g, px, y + 3, px + pw, y + h - 3, 4, 0x337CE38B);
                Shapes.outline(g, px, y + 3, px + pw, y + h - 3, 4, state ? 0x997CE38B : 0x60FFFFFF);
                Shapes.text(g, word, px + (pw - p.textWidth(word)) / 2, ty, state ? GREEN : MUTED);
            } else {
                boolean ask = reset && confirmReset;
                int tint = ask ? 0xFF8A80 : accent;
                String text = ask ? "Click again to reset" : label;
                if (primary || ask) {
                    Shapes.box(g, x, y, x + w, y + h, 4, Shapes.withAlpha(tint, hover ? 0x50 : 0x30));
                    Shapes.outline(g, x, y, x + w, y + h, 4, Shapes.withAlpha(tint, 0xB0));
                } else {
                    Shapes.box(g, x, y, x + w, y + h, 4, hover ? 0x3CFFFFFF : 0x26FFFFFF);
                    Shapes.outline(g, x, y, x + w, y + h, 4, 0x40FFFFFF);
                }
                Shapes.text(g, text, x + (w - p.textWidth(text)) / 2, ty, primary || ask ? 0xFF000000 | tint : TEXT);
            }
            if (focused) Shapes.outline(g, x - 2, y - 2, x + w + 2, y + h + 2, 4, 0xFFFFFFFF);
        }
    }
}