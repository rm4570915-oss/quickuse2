package com.magma.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;

import java.util.Random;

/** Только картинка и звук: действия игрока не меняются. */
public final class Effects {
    private static final Random RANDOM = new Random();
    private static boolean wasOnGround = true;
    private static int ticks;

    private Effects() {
    }

    private static void dust(ClientWorld world, double x, double y, double z, float offset, float size) {
        world.addParticle(new DustParticleEffect(Modules.color(offset) & 0xFFFFFF, size), x, y, z, 0, 0, 0);
    }

    public static void attack(ClientPlayerEntity player, ClientWorld world, Entity entity) {
        if (Modules.HIT.enabled) {
            for (int i = 0; i < (int) Modules.HIT.value(0); i++) {
                dust(world, entity.getParticleX(0.8), entity.getRandomBodyY(), entity.getParticleZ(0.8),
                        i / 25f, 1.2f);
                world.addParticle(ParticleTypes.END_ROD, entity.getX(), entity.getBodyY(0.6), entity.getZ(),
                        RANDOM.nextGaussian() * 0.08, RANDOM.nextGaussian() * 0.08,
                        RANDOM.nextGaussian() * 0.08);
            }
        }
        if (Modules.HIT_SOUND.enabled) {
            player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, Modules.HIT_SOUND.value(0));
        }
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (player == null || world == null || client.isPaused() || player.isSpectator() || player.isInvisible()) {
            return;
        }
        ticks++;
        boolean onGround = player.isOnGround();
        if (Modules.JUMP.enabled && wasOnGround && !onGround && player.getVelocity().y > 0) {
            float r = Modules.JUMP.value(0);
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI * 2 / 48;
                dust(world, player.getX() + Math.cos(a) * r, player.prevY + 0.05,
                        player.getZ() + Math.sin(a) * r, i / 48f, 1f);
            }
        }
        wasOnGround = onGround;

        double dx = player.getX() - player.prevX;
        double dz = player.getZ() - player.prevZ;
        if (Modules.TRAIL.enabled && dx * dx + dz * dz > 0.001) {
            dust(world, player.prevX, player.getY() + 0.1, player.prevZ, 0, 0.9f);
        }

        if (Modules.FIREFLIES.enabled && ticks % 4 == 0) {
            for (int i = 0; i < (int) Modules.FIREFLIES.value(0); i++) {
                dust(world, player.getX() + RANDOM.nextDouble() * 16 - 8, player.getY() + RANDOM.nextDouble() * 4,
                        player.getZ() + RANDOM.nextDouble() * 16 - 8, RANDOM.nextFloat(), 0.8f);
            }
        }

        if (client.options.getPerspective().isFirstPerson() || ticks % 3 != 0) {
            return; // шляпа и нимб только от третьего лица, чтобы не мешать обзору
        }
        double head = player.getY() + player.getHeight();
        if (Modules.HALO.enabled) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI * 2 / 16;
                dust(world, player.getX() + Math.cos(a) * 0.35, head + 0.35,
                        player.getZ() + Math.sin(a) * 0.35, i / 16f, 0.5f);
            }
        }
        if (Modules.HAT.enabled) {
            for (int ring = 0; ring < 4; ring++) {
                double r = 0.65 - ring * 0.17;
                int points = 22 - ring * 5;
                for (int i = 0; i < points; i++) {
                    double a = i * Math.PI * 2 / points;
                    dust(world, player.getX() + Math.cos(a) * r, head + ring * 0.1,
                            player.getZ() + Math.sin(a) * r, ring / 4f, 0.5f);
                }
            }
        }
    }
}
