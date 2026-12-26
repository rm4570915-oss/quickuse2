package com.example.visuals;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.MathHelper;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Настройки: какие эффекты включены и какой цвет. */
public final class Config {
    public enum Feature {
        WATERMARK("Панель с FPS и координатами"),
        TARGET("Карточка цели"),
        KEYS("Клавиши на экране"),
        ARMOR("Прочность брони"),
        CROSSHAIR("Красивый прицел"),
        HIT("Частицы при ударе"),
        JUMP("Круг при прыжке"),
        TRAIL("След за игроком"),
        EFFECTS("Таймеры эффектов"),
        COUNTERS("Тотемы, яблоки, жемчуг"),
        CPS("Счётчик кликов (CPS)"),
        DURABILITY("Предупреждение о поломке"),
        COMPASS("Компас сверху"),
        ZOOM("Плавный зум (клавиша C)");

        public final String title;

        Feature(String title) {
            this.title = title;
        }
    }

    public static final String[] COLORS = {"Радуга", "Фиолетовый", "Голубой", "Розовый", "Зелёный"};
    private static final int[] RGB = {0, 0x9B5CFF, 0x35D0FF, 0xFF5CA8, 0x4DFF9A};
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visuals.properties");
    private static final Properties PROPS = new Properties();

    private Config() {
    }

    public static boolean on(Feature feature) {
        return Boolean.parseBoolean(PROPS.getProperty(feature.name(), "true"));
    }

    public static void toggle(Feature feature) {
        PROPS.setProperty(feature.name(), Boolean.toString(!on(feature)));
        save();
    }

    public static String get(String key) {
        return PROPS.getProperty(key);
    }

    public static void set(String key, String value) {
        PROPS.setProperty(key, value);
        save();
    }

    public static void setColor(int index) {
        set("color", Integer.toString(index));
    }

    public static int colorIndex() {
        try {
            return Math.floorMod(Integer.parseInt(PROPS.getProperty("color", "0")), COLORS.length);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static int fixedColor(int index) {
        return index == 0 ? rgbRainbow(0) : RGB[index];
    }

    private static int rgbRainbow(float offset) {
        float hue = (System.currentTimeMillis() % 4000L) / 4000f + offset;
        return MathHelper.hsvToRgb(hue - (float) Math.floor(hue), 0.65f, 1f) & 0xFFFFFF;
    }

    /** Текущий цвет без прозрачности; offset сдвигает радугу. */
    public static int rgb(float offset) {
        int index = colorIndex();
        return index == 0 ? rgbRainbow(offset) : RGB[index];
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(FILE)) {
            PROPS.load(reader);
        } catch (IOException e) {
            System.err.println("[visuals] " + e);
        }
    }

    private static void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            PROPS.store(writer, "visuals");
        } catch (IOException e) {
            System.err.println("[visuals] " + e);
        }
    }
}
