package com.example.visuals;

import com.example.visuals.Config.Feature;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

public class VisualsClient implements ClientModInitializer {
    private final Random random = new Random();
    private KeyBinding menuKey;
    private KeyBinding zoomKey;
    private boolean wasOnGround = true;

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.visuals.menu",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.visuals"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.visuals.zoom",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.visuals"));
        HudRenderCallback.EVENT.register((context, counter) -> Hud.render(context));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        // Только эффект: удар игрока не меняется
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && Config.on(Feature.HIT) && !player.isSpectator()) {
                for (int i = 0; i < 25; i++) {
                    world.addParticle(new DustParticleEffect(Config.rgb(i / 25f), 1.2f),
                            entity.getParticleX(0.8), entity.getRandomBodyY(), entity.getParticleZ(0.8),
                            0, 0, 0);
                    world.addParticle(ParticleTypes.END_ROD,
                            entity.getX(), entity.getBodyY(0.6), entity.getZ(),
                            random.nextGaussian() * 0.08, random.nextGaussian() * 0.08,
                            random.nextGaussian() * 0.08);
                }
            }
            return ActionResult.PASS;
        });
    }

    private void tick(MinecraftClient client) {
        while (menuKey.wasPressed()) {
            client.setScreen(new MenuScreen());
        }
        Zoom.held = zoomKey.isPressed();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.isPaused() || player.isSpectator()
                || player.isInvisible()) {
            return;
        }

        boolean onGround = player.isOnGround();
        if (Config.on(Feature.JUMP) && wasOnGround && !onGround && player.getVelocity().y > 0) {
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI * 2 / 48;
                client.world.addParticle(new DustParticleEffect(Config.rgb(i / 48f), 1f),
                        player.getX() + Math.cos(a) * 0.9, player.prevY + 0.05,
                        player.getZ() + Math.sin(a) * 0.9, 0, 0, 0);
            }
        }
        wasOnGround = onGround;

        double dx = player.getX() - player.prevX;
        double dz = player.getZ() - player.prevZ;
        if (Config.on(Feature.TRAIL) && dx * dx + dz * dz > 0.001) {
            client.world.addParticle(new DustParticleEffect(Config.rgb(0), 0.9f),
                    player.prevX, player.getY() + 0.1, player.prevZ, 0, 0, 0);
        }
    }
}
