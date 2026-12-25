package org.polyfrost.oneconfig.api.hud.v1;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class LegacyHud extends Hud {
    public LegacyHud(String id, String title, Category category) { super(id, title, category); }
    public abstract float getWidth();
    public abstract float getHeight();
    public abstract void render(GuiGraphicsExtractor graphics);
}