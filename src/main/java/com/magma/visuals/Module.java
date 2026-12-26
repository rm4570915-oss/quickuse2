package com.magma.visuals;

import java.util.List;

public final class Module {
    public enum Category {
        VISUAL("Визуал"), UTILITY("Утилиты"), HUD("HUD");

        public final String title;

        Category(String title) {
            this.title = title;
        }
    }

    public final String id;
    public final String name;
    public final String about;
    public final Category category;
    public final List<Setting> settings;
    public boolean enabled;
    public int key = -1;

    // Положение и размер элемента HUD; x = -1 значит "по умолчанию"
    public int x = -1;
    public int y = -1;
    public int w;
    public int h;

    public Module(String id, String name, String about, Category category, boolean enabled, Setting... settings) {
        this.id = id;
        this.name = name;
        this.about = about;
        this.category = category;
        this.enabled = enabled;
        this.settings = List.of(settings);
    }

    public float value(int index) {
        return settings.get(index).value;
    }

    public void toggle() {
        enabled = !enabled;
        if (this == Modules.FPS_BOOST) {
            FpsBoost.apply(enabled);
        }
        Hud.notify(name + (enabled ? " включён" : " выключен"));
        Modules.save();
    }
}
