package com.magma.visuals;

import com.magma.visuals.Module.Category;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Колонки по разделам, настройки раскрываются под модулем, снизу поиск. */
public class MenuScreen extends Screen {
    private static final int COL_W = 112;
    private static final int COL_H = 230;
    private static final int GAP = 8;
    private static final String[] TITLES = {"Визуал", "Утилиты", "HUD", "Темы"};

    private static final int PANEL = 0xF2181B29;
    private static final int BORDER = 0xF2272B40;
    private static final int ROW = 0xFF202438;
    private static final int HOVER = 0xFF2A2F48;
    private static final int ON = 0xFF353B5C;
    private static final int GREY = 0xFF8A8FA8;

    /** Область, по которой можно щёлкнуть; заполняется во время отрисовки. */
    private record Hit(int x, int y, int w, int h, Click click) {
    }

    private interface Click {
        void run(int button);
    }

    private final List<Hit> hits = new ArrayList<>();
    private final float[] scroll = new float[4];
    private final int[] maxScroll = new int[4];
    private String search = "";
    private Module expanded;
    private Module binding;
    private Setting slider;
    private int sliderX;
    private int sliderW;
    private String tooltip;

    public MenuScreen() {
        super(Text.literal("Magma Visuals"));
        Anim.reset("menu.");
    }

    /** Меню одного размера на экране при любом "масштабе интерфейса". */
    private float scale() {
        Window window = client.getWindow();
        float pixels = Math.max(1.5f, Math.min(window.getFramebufferWidth() / 820f,
                window.getFramebufferHeight() / 500f));
        pixels = Math.min(pixels, window.getFramebufferWidth() / 490f);
        return (float) (pixels / window.getScaleFactor());
    }

    private int viewWidth() {
        return Math.round(width / scale());
    }

    private int viewHeight() {
        return Math.round(height / scale());
    }

    private int columnX(int column) {
        return (viewWidth() - (COL_W * 4 + GAP * 3)) / 2 + column * (COL_W + GAP);
    }

    private int columnY() {
        return (viewHeight() - COL_H - 30) / 2;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void center(DrawContext c, String s, int x, int y, int color) {
        Draw.text(c, s, x - Draw.width(s) / 2, y, color);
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
        hits.clear();
        tooltip = null;

        c.getMatrices().push();
        c.getMatrices().scale(s, s, 1f);
        for (int i = 0; i < 4; i++) {
            column(c, i, mx, my, s);
        }
        searchBox(c);
        if (tooltip != null) {
            int w = Draw.width(tooltip) + 14;
            int x = (viewWidth() - w) / 2;
            int y = columnY() - 22;
            Draw.round(c, x, y, w, 16, 6, PANEL);
            Draw.text(c, tooltip, x + 7, y + 4, 0xFFFFFFFF);
        }
        c.getMatrices().pop();
    }

    private void column(DrawContext c, int column, int mx, int my, float s) {
        float appear = Anim.to("menu.col" + column, 1f, 14f - column * 2, 0f);
        int x = columnX(column);
        int y = columnY() + Math.round((1f - appear) * 40);

        Draw.slab(c, x - 1, y - 1, COL_W + 2, COL_H + 2, 13, BORDER, 4);
        Draw.round(c, x, y, COL_W, COL_H, 12, PANEL);
        for (int i = 0; i < 3; i++) {
            Draw.round(c, x + 9, y + 9 + i * 3, 2, 1, 0, Modules.color(i * 0.1f));
            Draw.round(c, x + 12, y + 9 + i * 3, 6, 1, 0, 0xFFFFFFFF);
        }
        center(c, TITLES[column], x + COL_W / 2, y + 9, 0xFFFFFFFF);

        int top = y + 24;
        int bottom = y + COL_H - 8;
        scroll[column] = Math.max(0, Math.min(maxScroll[column], scroll[column]));
        float offset = Anim.to("menu.scroll" + column, scroll[column], 18f);

        // Обрезка задаётся в обычных координатах интерфейса, без нашего масштаба
        c.getMatrices().pop();
        c.enableScissor(Math.round(x * s), Math.round(top * s),
                Math.round((x + COL_W) * s), Math.round(bottom * s));
        c.getMatrices().push();
        c.getMatrices().scale(s, s, 1f);

        int cursor = top + 2 - Math.round(offset);
        if (column == 3) {
            for (int i = 0; i < Modules.THEMES.length; i++) {
                int index = i;
                boolean active = i == Modules.theme;
                boolean hover = inside(mx, my, x + 6, cursor, COL_W - 12, 18);
                Draw.slab(c, x + 6, cursor, COL_W - 12, 18, 7, active ? ON : hover ? HOVER : ROW, 2);
                Draw.text(c, Modules.THEMES[i], x + 13, cursor + 5, active ? 0xFFFFFFFF : GREY);
                Draw.round(c, x + COL_W - 30, cursor + 5, 8, 8, 4, Modules.color(i, 0.75f));
                Draw.round(c, x + COL_W - 19, cursor + 5, 8, 8, 4, Modules.color(i, 0.25f));
                hit(x + 6, cursor, COL_W - 12, 18, top, bottom, button -> {
                    Modules.theme = index;
                    Modules.save();
                });
                cursor += 21;
            }
        } else {
            Category category = Category.values()[column];
            for (Module m : Modules.ALL) {
                if (m.category == category && m.name.toLowerCase(Locale.ROOT).contains(search)) {
                    cursor = row(c, m, x + 6, cursor, mx, my, top, bottom) + 3;
                }
            }
        }
        c.disableScissor();
        maxScroll[column] = Math.max(0, cursor + Math.round(offset) - bottom);
    }

    private void hit(int x, int y, int w, int h, int top, int bottom, Click click) {
        int from = Math.max(y, top);
        int to = Math.min(y + h, bottom);
        if (to > from) {
            hits.add(new Hit(x, from, w, to - from, click));
        }
    }

    /** Строка модуля вместе с раскрытыми настройками; возвращает нижнюю границу. */
    private int row(DrawContext c, Module m, int x, int y, int mx, int my, int top, int bottom) {
        int w = COL_W - 12;
        boolean open = expanded == m;
        int full = 18 + 16;
        for (Setting setting : m.settings) {
            full += setting.isBool() ? 16 : 24;
        }
        int h = Math.round(Anim.to("menu.h." + m.id, open ? full + 3 : 18, 18f, 18));
        boolean hover = inside(mx, my, x, y, w, 18) && my >= top && my < bottom;
        float glow = Anim.to("menu.hover." + m.id, hover ? 1f : 0f, 14f);
        float on = Anim.to("menu.on." + m.id, m.enabled ? 1f : 0f, 14f);
        if (hover) {
            tooltip = m.about;
        }

        // под курсором плитка приподнимается
        int lift = Math.round(glow * 2);
        Draw.slab(c, x, y - lift, w, h, 7, Anim.mix(Anim.mix(ROW, HOVER, glow), ON, on), 2 + lift);
        int shift = Math.round(glow * 2);
        Draw.text(c, m.name, x + 7 + shift, y + 5 - lift, Anim.mix(GREY, 0xFFFFFFFF, on));
        if (m.enabled) {
            Draw.round(c, x + w - 17, y + 8 - lift, 3, 3, 1, Modules.color(0));
        }
        Draw.text(c, open ? "˅" : "›", x + w - 9, y + 4 - lift, 0xFFFFFFFF);
        hit(x, y, w, 18, top, bottom, button -> {
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT || (button == 0 && mx >= x + w - 13)) {
                expanded = expanded == m ? null : m;
                binding = null;
            } else if (button == 0) {
                m.toggle();
            }
        });

        int sy = y + 20;
        int end = y + h;
        if (h > 20) {
            String key = binding == m ? "..." : m.key < 0 ? "нет"
                    : InputUtil.fromKeyCode(m.key, 0).getLocalizedText().getString();
            if (sy + 14 <= end) {
                Draw.small(c, "Клавиша", x + 7, sy + 3, GREY);
                Draw.small(c, key, x + w - 8 - Math.round(Draw.width(key) * 0.8f), sy + 3, 0xFFFFFFFF);
                hit(x, sy, w, 14, top, bottom, button -> binding = m);
            }
            sy += 16;
            for (Setting setting : m.settings) {
                int height = setting.isBool() ? 16 : 24;
                if (sy + height - 2 > end) {
                    break;
                }
                if (setting.isBool()) {
                    Draw.small(c, setting.name, x + 7, sy + 3, GREY);
                    float t = Anim.to("menu.knob." + m.id + setting.id, setting.on() ? 1f : 0f, 18f);
                    Draw.round(c, x + w - 24, sy + 2, 17, 9, 4, Anim.mix(0xFF3A3F58, Modules.color(0), t));
                    Draw.round(c, x + w - 23 + Math.round(8 * t), sy + 3, 7, 7, 3, 0xFFFFFFFF);
                    hit(x, sy, w, 14, top, bottom, button -> {
                        setting.set(setting.on() ? 0 : 1);
                        Modules.save();
                    });
                } else {
                    String value = setting.value == Math.round(setting.value)
                            ? Integer.toString(Math.round(setting.value))
                            : String.format(Locale.ROOT, "%.1f", setting.value);
                    Draw.small(c, setting.name, x + 7, sy + 1, GREY);
                    Draw.small(c, value, x + w - 8 - Math.round(Draw.width(value) * 0.8f), sy + 1, 0xFFFFFFFF);
                    int bar = w - 14;
                    int filled = Math.round(bar * (setting.value - setting.min) / (setting.max - setting.min));
                    Draw.round(c, x + 7, sy + 14, bar, 3, 1, 0xFF3A3F58);
                    Draw.round(c, x + 7, sy + 14, filled, 3, 1, Modules.color(0));
                    Draw.round(c, x + 4 + filled, sy + 12, 7, 7, 3, 0xFFFFFFFF);
                    hit(x, sy + 9, w, 13, top, bottom, button -> {
                        slider = setting;
                        sliderX = x + 7;
                        sliderW = bar;
                        slide(mx);
                    });
                }
                sy += height;
            }
        }
        return end;
    }

    private void searchBox(DrawContext c) {
        int w = 140;
        int x = (viewWidth() - w) / 2;
        int y = columnY() + COL_H + 8;
        Draw.slab(c, x - 1, y - 1, w + 2, 20, 8, BORDER, 3);
        Draw.round(c, x, y, w, 18, 7, PANEL);
        String cursor = System.currentTimeMillis() % 1000 < 500 ? "|" : "";
        Draw.text(c, search.isEmpty() ? "Поиск" : search + cursor, x + 8, y + 5,
                search.isEmpty() ? GREY : 0xFFFFFFFF);
    }

    private void slide(double x) {
        float part = (float) ((x - sliderX) / sliderW);
        slider.set(slider.min + part * (slider.max - slider.min));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = mouseX / scale();
        double my = mouseY / scale();
        for (Hit hit : hits) {
            if (inside(mx, my, hit.x, hit.y, hit.w, hit.h)) {
                hit.click.run(button);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (slider != null) {
            slide(mouseX / scale());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (slider != null) {
            slider = null;
            Modules.save();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        double mx = mouseX / scale();
        for (int i = 0; i < 4; i++) {
            if (mx >= columnX(i) && mx < columnX(i) + COL_W) {
                scroll[i] -= (float) vertical * 21;
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding != null) {
            binding.key = keyCode == GLFW.GLFW_KEY_ESCAPE ? -1 : keyCode;
            binding = null;
            Modules.save();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (binding == null && search.length() < 18 && (Character.isLetterOrDigit(chr) || chr == ' ')) {
            search += String.valueOf(chr).toLowerCase(Locale.ROOT);
        }
        return true;
    }

    @Override
    public void removed() {
        Modules.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
