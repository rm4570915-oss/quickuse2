package com.magma.visuals;

/** Ползунок или галочка внутри модуля. */
public final class Setting {
    public final String id;
    public final String name;
    public final float min;
    public final float max;
    public final float step;
    public float value;

    private Setting(String id, String name, float value, float min, float max, float step) {
        this.id = id;
        this.name = name;
        this.value = value;
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public static Setting slider(String id, String name, float value, float min, float max, float step) {
        return new Setting(id, name, value, min, max, step);
    }

    public static Setting bool(String id, String name, boolean value) {
        return new Setting(id, name, value ? 1 : 0, 0, 1, 0);
    }

    public boolean isBool() {
        return step == 0;
    }

    public boolean on() {
        return value > 0.5f;
    }

    public void set(float v) {
        v = Math.max(min, Math.min(max, v));
        value = step == 0 ? v : Math.round(v / step) * step;
    }
}
