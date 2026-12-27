package com.magma.visuals;

import com.magma.visuals.Module.Category;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Список модулей, темы и сохранение настроек. */
public final class Modules {
    public static final List<Module> ALL = new ArrayList<>();
    public static final Properties PROPS = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("magmavisuals.properties");

    public static final Module CROSSHAIR = add("crosshair", "Прицел", "Круг заряда удара", Category.VISUAL, true,
            Setting.slider("radius", "Радиус", 7, 4, 14, 1));
    public static final Module HIT = add("hit", "Частицы удара", "Вспышка на цели", Category.VISUAL, true,
            Setting.slider("count", "Количество", 25, 5, 60, 5));
    public static final Module HIT_SOUND = add("hitsound", "Звук удара", "Щелчок при ударе", Category.VISUAL, false,
            Setting.slider("pitch", "Высота", 1.5f, 0.5f, 2f, 0.1f));
    public static final Module JUMP = add("jump", "Круг прыжка", "Кольцо под ногами", Category.VISUAL, true,
            Setting.slider("radius", "Радиус", 0.9f, 0.4f, 2f, 0.1f));
    public static final Module TRAIL = add("trail", "След", "Виден от 3-го лица", Category.VISUAL, false);
    public static final Module HAT = add("hat", "Шляпа", "Конус над головой (F5)", Category.VISUAL, false);
    public static final Module HALO = add("halo", "Нимб", "Кольцо над головой (F5)", Category.VISUAL, false);
    public static final Module FIREFLIES = add("fireflies", "Светлячки", "Частицы вокруг вас", Category.VISUAL, false,
            Setting.slider("count", "Густота", 2, 1, 8, 1));

    public static final Module ZOOM = add("zoom", "Зум", "Удерживайте клавишу", Category.UTILITY, true,
            Setting.slider("power", "Кратность", 3, 1.5f, 8, 0.5f));
    public static final Module FPS_BOOST = add("fps", "Режим FPS", "Меньше лишней графики", Category.UTILITY, false);
    public static final Module DURABILITY = add("durability", "Поломка", "Предупредит заранее", Category.UTILITY, true,
            Setting.slider("percent", "Порог, %", 10, 5, 30, 5));
    public static final Module BRIDGE = add("bridge", "Мост для оверлея",
            "Пишет magmavisuals-state.json для Magma Overlay", Category.UTILITY, false);

    public static final Module ISLAND = add("island", "Островок", "Время и уведомления", Category.HUD, true,
            Setting.bool("seconds", "Секунды", false));
    public static final Module WATERMARK = add("watermark", "Watermark", "Название, FPS, пинг", Category.HUD, true);
    public static final Module COORDS = add("coords", "Координаты", "XYZ на экране", Category.HUD, true);
    public static final Module TARGET = add("target", "Target HUD", "Здоровье цели", Category.HUD, true,
            Setting.bool("distance", "Дистанция", true));
    public static final Module POTIONS = add("potions", "Зелья", "Таймеры эффектов", Category.HUD, true);
    public static final Module ARMOR = add("armor", "Броня", "Прочность брони", Category.HUD, true);
    public static final Module ITEMS = add("items", "Предметы", "Тотемы, яблоки, жемчуг", Category.HUD, true);
    public static final Module KEYS = add("keys", "Клавиши", "WASD и мышь", Category.HUD, false);
    public static final Module CPS = add("cps", "CPS", "Клики в секунду", Category.HUD, false);
    public static final Module COMPASS = add("compass", "Компас", "Стороны света", Category.HUD, false);

    public static final Module INVENTORY = add("inventory", "Инвентарь", "Содержимое рюкзака", Category.HUD, false);

    public static final String[] THEMES = {"Магма", "Аметист", "Лёд", "Изумруд", "Сакура"};
    private static final int[][] COLORS = {
            {0xFF3D00, 0xFFB300}, {0x7B2FFF, 0xE05CFF}, {0x0090FF, 0x6FF0FF},
            {0x00B060, 0x9CFF6A}, {0xFF3D8B, 0xFFC1DA}};
    public static int theme;

    private Modules() {
    }

    private static Module add(String id, String name, String about, Category category, boolean on,
                              Setting... settings) {
        Module module = new Module(id, name, about, category, on, settings);
        ALL.add(module);
        return module;
    }

    /** Цвет темы: плавно переливается между двумя оттенками. */
    public static int color(float offset) {
        return color(theme, offset);
    }

    public static int color(int index, float offset) {
        double phase = (System.currentTimeMillis() % 3000L) / 3000.0 + offset;
        float t = (float) (0.5 + 0.5 * Math.sin(phase * Math.PI * 2));
        int a = COLORS[index][0];
        int b = COLORS[index][1];
        int result = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = (a >> shift) & 0xFF;
            int to = (b >> shift) & 0xFF;
            result |= Math.round(from + (to - from) * t) << shift;
        }
        return result;
    }

    public static void load() {
        ZOOM.key = GLFW.GLFW_KEY_C;
        if (!Files.exists(FILE)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(FILE)) {
            PROPS.load(reader);
            theme = Math.floorMod(Integer.parseInt(PROPS.getProperty("theme", "0")), THEMES.length);
            for (Module m : ALL) {
                m.enabled = Boolean.parseBoolean(PROPS.getProperty(m.id + ".on", Boolean.toString(m.enabled)));
                m.key = Integer.parseInt(PROPS.getProperty(m.id + ".key", Integer.toString(m.key)));
                m.x = Integer.parseInt(PROPS.getProperty(m.id + ".x", "-1"));
                m.y = Integer.parseInt(PROPS.getProperty(m.id + ".y", "-1"));
                for (Setting s : m.settings) {
                    s.set(Float.parseFloat(PROPS.getProperty(m.id + "." + s.id, Float.toString(s.value))));
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("[magmavisuals] " + e);
        }
    }

    public static void save() {
        PROPS.setProperty("theme", Integer.toString(theme));
        for (Module m : ALL) {
            PROPS.setProperty(m.id + ".on", Boolean.toString(m.enabled));
            PROPS.setProperty(m.id + ".key", Integer.toString(m.key));
            PROPS.setProperty(m.id + ".x", Integer.toString(m.x));
            PROPS.setProperty(m.id + ".y", Integer.toString(m.y));
            for (Setting s : m.settings) {
                PROPS.setProperty(m.id + "." + s.id, Float.toString(s.value));
            }
        }
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            PROPS.store(writer, "Magma Visuals");
        } catch (IOException e) {
            System.err.println("[magmavisuals] " + e);
        }
    }
}
