package com.magma.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class Draw {
    private Draw() {
    }

    /** Прямоугольник со скруглёнными углами. */
    public static void round(DrawContext c, int x, int y, int w, int h, int radius, int color) {
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - d * d));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        c.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, s, x, y, color);
    }

    public static void small(DrawContext c, String s, int x, int y, int color) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(0.7f, 0.7f, 1f);
        text(c, s, 0, 0, color);
        c.getMatrices().pop();
    }

    /** Текст с переливом цветов темы. */
    public static void gradient(DrawContext c, String s, int x, int y) {
        for (int i = 0; i < s.length(); i++) {
            String letter = s.substring(i, i + 1);
            text(c, letter, x, y, Modules.color(i * 0.04f));
            x += width(letter);
        }
    }

    public static int width(String s) {
        return MinecraftClient.getInstance().textRenderer.getWidth(s);
    }
}
