package com.magma.visuals;

import java.util.HashMap;
import java.util.Map;

/** Плавные переходы, не зависящие от FPS. */
public final class Anim {
    private static final class State {
        float value;
        long time;
    }

    private static final Map<String, State> STATES = new HashMap<>();

    private Anim() {
    }

    /** Значение с этим именем плавно движется к цели. */
    public static float to(String id, float target, float speed) {
        return to(id, target, speed, target);
    }

    public static float to(String id, float target, float speed, float start) {
        long now = System.nanoTime();
        State s = STATES.get(id);
        if (s == null) {
            s = new State();
            s.value = start;
            s.time = now;
            STATES.put(id, s);
        }
        float seconds = Math.min(0.1f, (now - s.time) / 1_000_000_000f);
        s.time = now;
        s.value += (target - s.value) * (1f - (float) Math.exp(-speed * seconds));
        return s.value;
    }

    public static void reset(String prefix) {
        STATES.keySet().removeIf(id -> id.startsWith(prefix));
    }

    /** Смесь двух цветов ARGB: 0 даёт a, 1 даёт b. */
    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int from = (a >>> shift) & 0xFF;
            int to = (b >>> shift) & 0xFF;
            result |= Math.round(from + (to - from) * t) << shift;
        }
        return result;
    }
}
