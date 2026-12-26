package com.magma.visuals;

import com.magma.visuals.Module.Category;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Меню: вкладки, модули в две колонки, правый клик открывает настройки. */
public class MenuScreen extends Screen {
    private static final int W = 340;
    private static final int H = 222;
    private static final int CARD_W = 156;
    private static final int CARD_H = 25;
    private static final int ROWS = 6;
    private static final String[] TABS = {"Визуал", "Утилиты", "HUD", "Темы"};

    private static int tab;
    private int scroll;
    private Module opened;
    private Setting slider;
    private boolean binding;
    private final long openedAt = System.currentTimeMillis();

    public MenuScreen() {
        super(Text.literal("Magma Visuals"));
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private List<Module> page() {
        Category category = Category.values()[tab];
        return Modules.ALL.stream().filter(m -> m.category == category).toList();
    }

    private int cardX(int i) {
        return left() + 10 + (i % 2) * (CARD_W + 8);
    }

    private int cardY(int i) {
        return top() + 46 + (i / 2 - scroll) * (CARD_H + 3);
    }

    private boolean visible(int i) {
        return i / 2 >= scroll && i / 2 < scroll + ROWS;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        float open = Math.min(1f, (System.currentTimeMillis() - openedAt) / 200f);
        c.getMatrices().push();
        c.getMatrices().translate(0, (1f - open) * (1f - open) * 30, 0);
        int x = left();
        int y = top();

        Draw.round(c, x - 1, y - 1, W + 2, H + 2, 11, 0xFF3A2620);
        Draw.round(c, x, y, W, H, 10, 0xFF120E10);
        Draw.gradient(c, "MAGMA VISUALS", x + 12, y + 8);

        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 10 + i * 81;
            int color = i == tab ? Modules.color(0)
                    : inside(mouseX, mouseY, tx, y + 23, 77, 17) ? 0xFF2C2326 : 0xFF1C1619;
            Draw.round(c, tx, y + 23, 77, 17, 8, color);
            Draw.text(c, TABS[i], tx + (77 - Draw.width(TABS[i])) / 2, y + 28, 0xFFFFFFFF);
        }

        if (opened != null) {
            settings(c, mouseX, mouseY);
        } else if (tab == 3) {
            for (int i = 0; i < Modules.THEMES.length; i++) {
                int cx = cardX(i);
                int cy = cardY(i);
                if (i == Modules.theme) {
                    Draw.round(c, cx - 1, cy - 1, CARD_W + 2, CARD_H + 2, 7, Modules.color(0));
                }
                Draw.round(c, cx, cy, CARD_W, CARD_H, 6, 0xFF1C1619);
                Draw.text(c, Modules.THEMES[i], cx + 9, cy + 9, 0xFFFFFFFF);
                Draw.round(c, cx + CARD_W - 40, cy + 7, 11, 11, 5, Modules.color(i, 0.75f));
                Draw.round(c, cx + CARD_W - 24, cy + 7, 11, 11, 5, Modules.color(i, 0.25f));
            }
        } else {
            List<Module> page = page();
            for (int i = 0; i < page.size(); i++) {
                if (!visible(i)) {
                    continue;
                }
                Module m = page.get(i);
                int cx = cardX(i);
                int cy = cardY(i);
                Draw.round(c, cx, cy, CARD_W, CARD_H, 6,
                        inside(mouseX, mouseY, cx, cy, CARD_W, CARD_H) ? 0xFF2C2326 : 0xFF1C1619);
                if (m.enabled) {
                    c.fill(cx + 1, cy + 6, cx + 3, cy + CARD_H - 6, Modules.color(i * 0.05f));
                }
                Draw.text(c, m.name, cx + 9, cy + 4, m.enabled ? 0xFFFFFFFF : 0xFF9A8E8B);
                Draw.small(c, m.about, cx + 9, cy + 16, 0xFF75696A);
                toggle(c, cx + CARD_W - 27, cy + 7, m.enabled);
            }
        }
        Draw.small(c, "ЛКМ - вкл/выкл   ПКМ - настройки   HUD двигается при открытом чате",
                x + 12, y + H - 10, 0xFF75696A);
        c.getMatrices().pop();
    }

    private void toggle(DrawContext c, int x, int y, boolean on) {
        Draw.round(c, x, y, 20, 10, 5, on ? Modules.color(0) : 0xFF3A3033);
        Draw.round(c, x + (on ? 11 : 1), y + 1, 8, 8, 4, 0xFFFFFFFF);
    }

    private void settings(DrawContext c, int mouseX, int mouseY) {
        int x = left() + 10;
        int y = top() + 46;
        Draw.round(c, x, y, 60, 17, 6, inside(mouseX, mouseY, x, y, 60, 17) ? 0xFF2C2326 : 0xFF1C1619);
        Draw.text(c, "< Назад", x + 9, y + 5, 0xFFFFFFFF);
        Draw.text(c, opened.name, x + 70, y + 5, Modules.color(0));

        Draw.round(c, x, y + 22, W - 20, 22, 6, 0xFF1C1619);
        String key = binding ? "нажмите клавишу (Esc - убрать)"
                : opened.key < 0 ? "нет"
                : InputUtil.fromKeyCode(opened.key, 0).getLocalizedText().getString();
        Draw.text(c, "Клавиша: " + key, x + 9, y + 29, 0xFFFFFFFF);

        for (int i = 0; i < opened.settings.size(); i++) {
            Setting s = opened.settings.get(i);
            int sy = y + 48 + i * 28;
            Draw.round(c, x, sy, W - 20, 25, 6, 0xFF1C1619);
            if (s.isBool()) {
                Draw.text(c, s.name, x + 9, sy + 9, 0xFFFFFFFF);
                toggle(c, x + W - 50, sy + 7, s.on());
            } else {
                String value = s.value == Math.round(s.value)
                        ? Integer.toString(Math.round(s.value)) : String.format("%.1f", s.value);
                Draw.text(c, s.name + ": " + value, x + 9, sy + 5, 0xFFFFFFFF);
                int bar = W - 38;
                int filled = (int) (bar * (s.value - s.min) / (s.max - s.min));
                Draw.round(c, x + 9, sy + 17, bar, 4, 2, 0xFF3A3033);
                Draw.round(c, x + 9, sy + 17, filled, 4, 2, Modules.color(0));
                Draw.round(c, x + 6 + filled, sy + 15, 7, 7, 3, 0xFFFFFFFF);
            }
        }
    }

    private void slide(double mouseX) {
        float part = (float) ((mouseX - left() - 19) / (W - 38));
        slider.set(slider.min + part * (slider.max - slider.min));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left();
        int y = top();
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, x + 10 + i * 81, y + 23, 77, 17)) {
                tab = i;
                scroll = 0;
                opened = null;
                binding = false;
                return true;
            }
        }
        if (opened != null) {
            if (inside(mx, my, x + 10, y + 46, 60, 17)) {
                opened = null;
                binding = false;
            } else if (inside(mx, my, x + 10, y + 68, W - 20, 22)) {
                binding = true;
            } else {
                for (int i = 0; i < opened.settings.size(); i++) {
                    if (inside(mx, my, x + 10, y + 94 + i * 28, W - 20, 25)) {
                        Setting s = opened.settings.get(i);
                        if (s.isBool()) {
                            s.set(s.on() ? 0 : 1);
                            Modules.save();
                        } else {
                            slider = s;
                            slide(mx);
                        }
                    }
                }
            }
            return true;
        }
        if (tab == 3) {
            for (int i = 0; i < Modules.THEMES.length; i++) {
                if (inside(mx, my, cardX(i), cardY(i), CARD_W, CARD_H)) {
                    Modules.theme = i;
                    Modules.save();
                    return true;
                }
            }
            return false;
        }
        List<Module> page = page();
        for (int i = 0; i < page.size(); i++) {
            if (visible(i) && inside(mx, my, cardX(i), cardY(i), CARD_W, CARD_H)) {
                if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    opened = page.get(i);
                } else {
                    page.get(i).toggle();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (slider != null) {
            slide(mx);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (slider != null) {
            slider = null;
            Modules.save();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (opened == null && tab != 3) {
            int max = Math.max(0, (page().size() + 1) / 2 - ROWS);
            scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(vertical)));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding) {
            opened.key = keyCode == GLFW.GLFW_KEY_ESCAPE ? -1 : keyCode;
            binding = false;
            Modules.save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
