package com.example.visuals;

import com.example.visuals.Config.Feature;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** Тёмное окно с боковой панелью и карточками. */
public class MenuScreen extends Screen {
    private static final int W = 360;
    private static final int H = 230;
    private static final int SIDE = 88;
    private static final int CARD_W = 126;
    private static final int CARD_H = 34;

    private static final String[] TABS = {"HUD", "Визуалы", "Утилиты", "Настройки"};

    private record Card(Feature feature, String title, String about) {
    }

    private static final List<List<Card>> PAGES = List.of(
            List.of(new Card(Feature.WATERMARK, "Инфо-панель", "FPS, пинг, координаты"),
                    new Card(Feature.TARGET, "Цель", "Здоровье и дистанция"),
                    new Card(Feature.KEYS, "Клавиши", "WASD и мышь на экране"),
                    new Card(Feature.ARMOR, "Броня", "Прочность у хотбара"),
                    new Card(Feature.EFFECTS, "Эффекты", "Сколько им осталось"),
                    new Card(Feature.COUNTERS, "Предметы", "Тотемы, яблоки, жемчуг"),
                    new Card(Feature.CPS, "CPS", "Клики в секунду"),
                    new Card(Feature.COMPASS, "Компас", "Стороны света сверху"),
                    new Card(Feature.DURABILITY, "Поломка", "Предупредит заранее")),
            List.of(new Card(Feature.CROSSHAIR, "Прицел", "Круг заряда удара"),
                    new Card(Feature.HIT, "Частицы", "Эффект при ударе"),
                    new Card(Feature.JUMP, "Прыжок", "Круг под ногами"),
                    new Card(Feature.TRAIL, "След", "Тянется за вами")),
            List.of(new Card(Feature.ZOOM, "Зум", "Удерживайте C")),
            List.of());

    private static int tab;

    private final float[] knobs = new float[Feature.values().length];
    private final long opened = System.currentTimeMillis();

    public MenuScreen() {
        super(Text.literal("Visuals"));
        for (Feature f : Feature.values()) {
            knobs[f.ordinal()] = Config.on(f) ? 1f : 0f;
        }
    }

    /** На маленьком экране окно уменьшается целиком. */
    private float scale() {
        return Math.min(1f, Math.min(width / (W + 10f), height / (H + 10f)));
    }

    private int left() {
        return Math.round((width / scale() - W) / 2);
    }

    private int top() {
        return Math.round((height / scale() - H) / 2);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int cardX(int left, int i) {
        return left + SIDE + 10 + (i % 2) * (CARD_W + 6);
    }

    private static int cardY(int top, int i) {
        return top + 32 + (i / 2) * (CARD_H + 5);
    }

    private void text(DrawContext c, String s, int x, int y, float size, int color) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(size, size, 1f);
        c.drawTextWithShadow(textRenderer, s, 0, 0, color);
        c.getMatrices().pop();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        float s = scale();
        int mx = Math.round(mouseX / s);
        int my = Math.round(mouseY / s);
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 200f);
        int x = left();
        int y = top() + Math.round((1f - open) * (1f - open) * 30);
        int accent = 0xFF000000 | Config.rgb(0);

        c.getMatrices().push();
        c.getMatrices().scale(s, s, 1f);

        Draw.round(c, x - 1, y - 1, W + 2, H + 2, 11, 0xFF2A2A30);
        Draw.round(c, x, y, W, H, 10, 0xFF121215);
        c.fill(x + SIDE, y + 8, x + SIDE + 1, y + H - 8, 0xFF26262C);

        Draw.round(c, x + 10, y + 10, 14, 14, 4, accent);
        c.drawCenteredTextWithShadow(textRenderer, "V", x + 17, y + 13, 0xFFFFFFFF);
        text(c, "Visuals", x + 29, y + 13, 1f, 0xFFFFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 36 + i * 22;
            if (i == tab) {
                Draw.round(c, x + 8, ty, SIDE - 16, 18, 6, accent);
            } else if (inside(mx, my, x + 8, ty, SIDE - 16, 18)) {
                Draw.round(c, x + 8, ty, SIDE - 16, 18, 6, 0xFF222228);
            }
            text(c, TABS[i], x + 16, ty + 5, 1f, i == tab ? 0xFFFFFFFF : 0xFF9A9AA5);
        }

        // Имя игрока внизу боковой панели
        if (client != null && client.player != null) {
            String name = textRenderer.trimToWidth(client.player.getName().getString(), 96);
            text(c, name, x + 10, y + H - 17, 0.75f, 0xFF9A9AA5);
        }

        text(c, TABS[tab], x + SIDE + 12, y + 13, 1f, 0xFFFFFFFF);

        List<Card> page = PAGES.get(tab);
        for (int i = 0; i < page.size(); i++) {
            Card card = page.get(i);
            int cx = cardX(x, i);
            int cy = cardY(y, i);
            Draw.round(c, cx, cy, CARD_W, CARD_H, 7,
                    inside(mx, my, cx, cy, CARD_W, CARD_H) ? 0xFF222228 : 0xFF1A1A1F);
            text(c, card.title(), cx + 8, cy + 7, 0.9f, 0xFFFFFFFF);
            text(c, card.about(), cx + 8, cy + 21, 0.7f, 0xFF77777F);
            toggle(c, cx + CARD_W - 28, cy + 6, Config.on(card.feature()), card.feature().ordinal(), delta);
        }

        if (tab == 2) {
            int cx = cardX(x, 1);
            int cy = cardY(y, 1);
            boolean boost = FpsBoost.enabled();
            Draw.round(c, cx, cy, CARD_W, CARD_H, 7,
                    inside(mx, my, cx, cy, CARD_W, CARD_H) ? 0xFF222228 : 0xFF1A1A1F);
            text(c, "Режим FPS", cx + 8, cy + 7, 0.9f, 0xFFFFFFFF);
            text(c, "Меньше лишней графики", cx + 8, cy + 21, 0.7f, 0xFF77777F);
            Draw.round(c, cx + CARD_W - 28, cy + 6, 20, 10, 5, boost ? accent : 0xFF38383F);
            Draw.round(c, cx + CARD_W - (boost ? 16 : 26), cy + 7, 8, 8, 4, 0xFFFFFFFF);
        }

        if (tab == 3) {
            int cx = x + SIDE + 10;
            Draw.round(c, cx, y + 32, CARD_W * 2 + 6, 56, 7, 0xFF1A1A1F);
            text(c, "Цвет акцента: " + Config.COLORS[Config.colorIndex()], cx + 10, y + 40, 0.9f, 0xFFFFFFFF);
            for (int i = 0; i < Config.COLORS.length; i++) {
                int dot = cx + 10 + i * 26;
                if (i == Config.colorIndex()) {
                    Draw.round(c, dot - 2, y + 58, 22, 22, 11, 0xFFFFFFFF);
                }
                Draw.round(c, dot, y + 60, 18, 18, 9, 0xFF000000 | Config.fixedColor(i));
            }
        }
        c.getMatrices().pop();
    }

    private void toggle(DrawContext c, int x, int y, boolean on, int index, float delta) {
        knobs[index] += ((on ? 1f : 0f) - knobs[index]) * Math.min(1f, delta * 0.6f);
        Draw.round(c, x, y, 20, 10, 5, on ? 0xFF000000 | Config.rgb(0) : 0xFF38383F);
        Draw.round(c, x + 2 + Math.round(knobs[index] * 10) - 1, y + 1, 8, 8, 4, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        double mx = mouseX / scale();
        double my = mouseY / scale();
        int x = left();
        int y = top();
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, x + 8, y + 36 + i * 22, SIDE - 16, 18)) {
                tab = i;
                return true;
            }
        }
        List<Card> page = PAGES.get(tab);
        for (int i = 0; i < page.size(); i++) {
            if (inside(mx, my, cardX(x, i), cardY(y, i), CARD_W, CARD_H)) {
                Config.toggle(page.get(i).feature());
                return true;
            }
        }
        if (tab == 2 && inside(mx, my, cardX(x, 1), cardY(y, 1), CARD_W, CARD_H)) {
            FpsBoost.toggle();
            return true;
        }
        if (tab == 3) {
            for (int i = 0; i < Config.COLORS.length; i++) {
                if (inside(mx, my, x + SIDE + 20 + i * 26, y + 60, 18, 18)) {
                    Config.setColor(i);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
