package com.magma.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Draw {
    private static final Style FONT = Style.EMPTY.withFont(Identifier.of("magmavisuals", "ui"));

    private Draw() {
    }

    /** Скруглённый прямоугольник со сглаженными краями (рисуется в пикселях экрана). */
    public static void round(DrawContext c, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        float p = (float) (c.getMatrices().peek().getPositionMatrix().m00()
                * MinecraftClient.getInstance().getWindow().getScaleFactor());
        if (p <= 0) {
            p = 1;
        }
        int pw = Math.round(w * p);
        int ph = Math.round(h * p);
        int r = Math.max(0, Math.min(Math.round(radius * p), Math.min(pw, ph) / 2));
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(1f / p, 1f / p, 1f);
        int alpha = color >>> 24;
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            double inset = r - Math.sqrt((double) r * r - d * d);
            int full = (int) Math.ceil(inset);
            int edge = ((int) (alpha * (full - inset)) << 24) | (color & 0xFFFFFF);
            for (int row : new int[]{i, ph - i - 1}) {
                c.fill(full, row, pw - full, row + 1, color);
                if (full > 0 && (edge >>> 24) > 3) {
                    c.fill(full - 1, row, full, row + 1, edge);
                    c.fill(pw - full, row, pw - full + 1, row + 1, edge);
                }
            }
        }
        c.fill(0, r, pw, ph - r, color);
        c.getMatrices().pop();
    }

    /** Объёмная плитка: мягкая тень, боковая грань толщиной depth и блик сверху. */
    public static void slab(DrawContext c, int x, int y, int w, int h, int radius, int color, int depth) {
        for (float i = 2f; i > 0; i -= 0.5f) {
            int grow = Math.round(i * 2);
            c.getMatrices().push();
            c.getMatrices().translate(x - i, y - i + depth + 1, 0);
            c.getMatrices().scale(0.5f, 0.5f, 1f);
            round(c, 0, 0, w * 2 + grow * 2, h * 2 + grow * 2, (radius + 1) * 2, 0x0C000000);
            c.getMatrices().pop();
        }
        if (depth > 0) {
            round(c, x, y + depth, w, h, radius, Anim.mix(color, 0xFF05060A, 0.55f));
        }
        round(c, x, y, w, h, radius, color);
        int edge = Math.min(radius, w / 2);
        c.fill(x + edge, y, x + w - edge, y + 1, 0x38FFFFFF);
    }

    private static Text styled(String s) {
        return Text.literal(s).setStyle(FONT);
    }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        c.drawText(MinecraftClient.getInstance().textRenderer, styled(s), x, y, color, false);
    }

    public static void small(DrawContext c, String s, int x, int y, int color) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(0.8f, 0.8f, 1f);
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
        return MinecraftClient.getInstance().textRenderer.getWidth(styled(s));
    }
}
