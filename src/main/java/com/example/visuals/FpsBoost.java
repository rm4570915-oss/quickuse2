package com.example.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.particle.ParticlesMode;

/** Выключает в настройках игры то, что ест FPS, и потом возвращает как было. */
public final class FpsBoost {
    private FpsBoost() {
    }

    public static boolean enabled() {
        return Config.get("boost") != null && !Config.get("boost").isEmpty();
    }

    public static void toggle() {
        GameOptions options = MinecraftClient.getInstance().options;
        if (enabled()) {
            String[] old = Config.get("boost").split(",");
            options.getCloudRenderMode().setValue(CloudRenderMode.valueOf(old[0]));
            options.getParticles().setValue(ParticlesMode.valueOf(old[1]));
            options.getEntityShadows().setValue(Boolean.parseBoolean(old[2]));
            options.getBiomeBlendRadius().setValue(Integer.parseInt(old[3]));
            Config.set("boost", "");
        } else {
            Config.set("boost", options.getCloudRenderMode().getValue().name() + ","
                    + options.getParticles().getValue().name() + ","
                    + options.getEntityShadows().getValue() + ","
                    + options.getBiomeBlendRadius().getValue());
            options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
            options.getParticles().setValue(ParticlesMode.DECREASED);
            options.getEntityShadows().setValue(false);
            options.getBiomeBlendRadius().setValue(0);
        }
        options.write();
    }
}
