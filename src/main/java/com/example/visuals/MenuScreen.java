package com.example.visuals;

import com.example.visuals.Config.Feature;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** Меню с вкладками и анимированными переключателями. */
public class MenuScreen extends Screen {
    private static final int W = 260;
    private static final int H = 210;
    private static final String[] TABS = {"HUD", "Эффекты", "Прочее"};
    private static final List<List<Feature>> PAGES = List.of(
            List.of(Feature.WATERMARK, Feature.TARGET, Feature.KEYS, Feature.ARMOR,
                    Feature.EFFECTS, Feature.COUNTERS),
            List.of(Feature.CROSSHAIR, Feature.HIT, Feature.JUMP, Feature.TRAIL),
            List.of(Feature.CPS, Feature.DURABILITY, Feature.COMPASS, Feature.ZOOM));
    private static int tab;

    private final float[] knobs = new float[Feature.values().length];
    private final long opened = System.currentTimeMillis();

    public MenuScreen() {
        super(Text.literal("Visuals"));
        for (Feature f : Feature.values()) {
            knobs[f.ordinal()] = Config.on(f) ? 1f : 0f;
        }
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    /** Прямоугольник со скруглёнными углами. */
    private static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 2, y, x + w - 2, y + 1, color);
        c.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        c.fill(x, y + 2, x + w, y + h - 2, color);
        c.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        c.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x70000000);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 180f);
        int x = left();
        int y = top() + Math.round((1f - open) * (1f - open) * 30);
        int accent = 0xFF000000 | Config.rgb(0);

        round(c, x, y, W, H, 0xF0121218);
        for (int i = 4; i < W - 4; i++) {
            c.fill(x + i, y, x + i + 1, y + 2, 0xFF000000 | Config.rgb(i / 400f));
        }
        c.drawTextWithShadow(textRenderer, "VISUALS", x + 12, y + 11, accent);
        c.drawTextWithShadow(textRenderer, "2.0", x + 60, y + 11, 0xFF707080);

        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 10 + i * 82;
            boolean hover = inside(mouseX, mouseY, tx, y + 26, 76, 18);
            round(c, tx, y + 26, 76, 18, i == tab ? accent : hover ? 0xFF2C2C3A : 0xFF1E1E28);
            c.drawCenteredTextWithShadow(textRenderer, TABS[i], tx + 38, y + 31, 0xFFFFFFFF);
        }

        List<Feature> page = PAGES.get(tab);
        for (int i = 0; i < page.size(); i++) {
            Feature f = page.get(i);
            row(c, x, y + 50 + i * 21, f.title, Config.on(f), f.ordinal(), mouseX, mouseY, delta);
        }
        if (tab == 2) {
            boolean boost = FpsBoost.enabled();
            int by = y + 50 + page.size() * 21;
            round(c, x + 10, by, W - 20, 19, boost ? 0xFF1F4D32 : 0xFF1E1E28);
            c.drawCenteredTextWithShadow(textRenderer,
                    boost ? "Режим FPS включён (нажмите, чтобы вернуть)" : "Включить режим FPS",
                    x + W / 2, by + 6, 0xFFFFFFFF);
        }

        c.drawTextWithShadow(textRenderer, "Цвет", x + 12, y + H - 22, 0xFFB0B0C0);
        for (int i = 0; i < Config.COLORS.length; i++) {
            int cx = x + 50 + i * 22;
            if (i == Config.colorIndex()) {
                round(c, cx - 2, y + H - 27, 20, 20, 0xFFFFFFFF);
            }
            round(c, cx, y + H - 25, 16, 16, 0xFF000000 | Config.fixedColor(i));
        }
        c.drawTextWithShadow(textRenderer, Config.COLORS[Config.colorIndex()], x + 168, y + H - 22, 0xFFB0B0C0);
    }

    private void row(DrawContext c, int x, int y, String title, boolean on, int index,
                     int mouseX, int mouseY, float delta) {
        boolean hover = inside(mouseX, mouseY, x + 10, y, W - 20, 19);
        round(c, x + 10, y, W - 20, 19, hover ? 0xFF2C2C3A : 0xFF1E1E28);
        c.drawTextWithShadow(textRenderer, title, x + 18, y + 6, 0xFFFFFFFF);

        knobs[index] += ((on ? 1f : 0f) - knobs[index]) * Math.min(1f, delta * 0.6f);
        int sx = x + W - 44;
        round(c, sx, y + 4, 26, 11, on ? 0xFF000000 | Config.rgb(0) : 0xFF404050);
        round(c, sx + 2 + Math.round(knobs[index] * 15), y + 6, 7, 7, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) {
            return false;
        }
        int x = left();
        int y = top();
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, x + 10 + i * 82, y + 26, 76, 18)) {
                tab = i;
                return true;
            }
        }
        List<Feature> page = PAGES.get(tab);
        for (int i = 0; i < page.size(); i++) {
            if (inside(mx, my, x + 10, y + 50 + i * 21, W - 20, 19)) {
                Config.toggle(page.get(i));
                return true;
            }
        }
        if (tab == 2 && inside(mx, my, x + 10, y + 50 + page.size() * 21, W - 20, 19)) {
            FpsBoost.toggle();
            return true;
        }
        for (int i = 0; i < Config.COLORS.length; i++) {
            if (inside(mx, my, x + 50 + i * 22, y + H - 25, 16, 16)) {
                Config.setColor(i);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
