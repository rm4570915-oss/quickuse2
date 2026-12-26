package com.magma.visuals;

/** Плавное приближение: множитель угла обзора. */
public final class Zoom {
    public static boolean held;
    private static float current = 1f;
    private static long last = System.nanoTime();

    private Zoom() {
    }

    public static float factor() {
        long now = System.nanoTime();
        float seconds = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;
        float goal = held && Modules.ZOOM.enabled ? 1f / Modules.ZOOM.value(0) : 1f;
        current += (goal - current) * (1f - (float) Math.exp(-14f * seconds));
        return current;
    }
}
