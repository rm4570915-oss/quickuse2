package com.magma.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Объёмные визуалы в мире. Только картинка и звук: действия игрока не меняются,
 * проверка глубины включена, поэтому сквозь стены ничего не видно.
 */
public final class Effects {
    private static final Random RANDOM = new Random();
    private static final Vec3d LIGHT = new Vec3d(0.4, 0.85, 0.35).normalize();

    private record Shard(Vec3d start, Vec3d speed, long born, float offset) {
    }

    private record Ring(Vec3d center, long born, float radius) {
    }

    private record Point(Vec3d pos, long born) {
    }

    private record Firefly(Vec3d pos, long born, float offset) {
    }

    private static final List<Shard> SHARDS = new ArrayList<>();
    private static final List<Ring> RINGS = new ArrayList<>();
    private static final List<Point> TRAIL = new ArrayList<>();
    private static final List<Firefly> FIREFLIES = new ArrayList<>();
    private static ClientWorld lastWorld;
    private static boolean wasOnGround = true;

    private static VertexConsumer buffer;
    private static Matrix4f matrix;
    private static Vec3d camera;

    private Effects() {
    }

    public static void attack(ClientPlayerEntity player, ClientWorld world, Entity entity) {
        if (Modules.HIT.enabled) {
            long now = System.currentTimeMillis();
            Vec3d center = entity.getPos().add(0, entity.getHeight() * 0.6, 0);
            for (int i = 0; i < (int) Modules.HIT.value(0); i++) {
                Vec3d speed = new Vec3d(RANDOM.nextGaussian(), Math.abs(RANDOM.nextGaussian()) + 0.4,
                        RANDOM.nextGaussian()).multiply(1.3);
                SHARDS.add(new Shard(center, speed, now, i / 25f));
            }
        }
        if (Modules.HIT_SOUND.enabled) {
            player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, Modules.HIT_SOUND.value(0));
        }
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (world != lastWorld) {
            lastWorld = world;
            SHARDS.clear();
            RINGS.clear();
            TRAIL.clear();
            FIREFLIES.clear();
        }
        long now = System.currentTimeMillis();
        SHARDS.removeIf(s -> now - s.born > 900);
        RINGS.removeIf(r -> now - r.born > 800);
        TRAIL.removeIf(p -> now - p.born > 900);
        FIREFLIES.removeIf(f -> now - f.born > 4000);
        if (player == null || world == null || client.isPaused() || player.isSpectator() || player.isInvisible()) {
            return;
        }
        boolean onGround = player.isOnGround();
        if (Modules.JUMP.enabled && wasOnGround && !onGround && player.getVelocity().y > 0) {
            RINGS.add(new Ring(new Vec3d(player.getX(), player.prevY + 0.05, player.getZ()), now,
                    Modules.JUMP.value(0)));
        }
        wasOnGround = onGround;

        double dx = player.getX() - player.prevX;
        double dz = player.getZ() - player.prevZ;
        if (Modules.TRAIL.enabled && dx * dx + dz * dz > 0.001) {
            TRAIL.add(new Point(player.getPos(), now));
        }
        if (Modules.FIREFLIES.enabled && FIREFLIES.size() < (int) Modules.FIREFLIES.value(0) * 20) {
            for (int i = 0; i < (int) Modules.FIREFLIES.value(0); i++) {
                FIREFLIES.add(new Firefly(player.getPos().add(RANDOM.nextDouble() * 16 - 8,
                        RANDOM.nextDouble() * 4, RANDOM.nextDouble() * 16 - 8), now, RANDOM.nextFloat()));
            }
        }
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        VertexConsumerProvider consumers = context.consumers();
        if (player == null || consumers == null || context.matrixStack() == null) {
            return;
        }
        camera = context.camera().getPos();
        matrix = context.matrixStack().peek().getPositionMatrix();
        buffer = consumers.getBuffer(RenderLayer.getDebugQuads());
        long now = System.currentTimeMillis();

        if (Modules.HIT.enabled) {
            for (Shard s : SHARDS) {
                double t = (now - s.born) / 1000.0;
                Vec3d pos = s.start.add(s.speed.multiply(t)).add(0, -4 * t * t, 0);
                float fade = 1f - (float) (t / 0.9);
                crystal(pos, 0.07 * fade + 0.02, t * 9 + s.offset * 7, Modules.color(s.offset), fade);
            }
        }
        if (Modules.JUMP.enabled) {
            for (Ring r : RINGS) {
                float t = (now - r.born) / 800f;
                double radius = r.radius * (0.35 + 0.9 * (1 - (1 - t) * (1 - t)));
                torus(r.center, radius, 0.05 * (1 - t) + 0.01, 1 - t);
            }
        }
        if (Modules.TRAIL.enabled) {
            for (int i = 1; i < TRAIL.size(); i++) {
                Point a = TRAIL.get(i - 1);
                Point b = TRAIL.get(i);
                if (b.born - a.born > 120 || client.options.getPerspective().isFirstPerson()) {
                    continue;
                }
                int from = tint(Modules.color(i / 30f), 1f, 0.7f * (1 - (now - a.born) / 900f));
                int to = tint(Modules.color((i + 1) / 30f), 1f, 0.7f * (1 - (now - b.born) / 900f));
                vertex(a.pos.add(0, 0.1, 0), from);
                vertex(b.pos.add(0, 0.1, 0), to);
                vertex(b.pos.add(0, 0.9, 0), tint(to, 1f, 0f));
                vertex(a.pos.add(0, 0.9, 0), tint(from, 1f, 0f));
            }
        }
        if (Modules.FIREFLIES.enabled) {
            for (Firefly f : FIREFLIES) {
                double age = (now - f.born) / 1000.0;
                float fade = (float) Math.max(0, Math.sin(Math.PI * Math.min(1, age / 4)));
                double phase = f.offset * 20;
                Vec3d pos = f.pos.add(Math.sin(age + phase) * 0.4, Math.sin(age * 1.7 + phase) * 0.25,
                        Math.cos(age + phase) * 0.4);
                crystal(pos, 0.035, age * 2 + phase, Modules.color(f.offset), fade);
                crystal(pos, 0.09, -age + phase, Modules.color(f.offset), fade * 0.2f);
            }
        }

        // шляпа и нимб только от третьего лица, чтобы не мешать обзору
        if (!client.options.getPerspective().isFirstPerson() && !player.isInvisible() && !player.isSpectator()) {
            float delta = context.tickCounter().getTickDelta(false);
            Vec3d head = player.getLerpedPos(delta).add(0, player.getHeight(), 0);
            if (Modules.HAT.enabled) {
                hat(head.add(0, -0.08, 0));
            }
            if (Modules.HALO.enabled) {
                double bob = Math.sin(now / 400.0) * 0.04;
                torus(head.add(0, (Modules.HAT.enabled ? 0.65 : 0.35) + bob, 0), 0.32, 0.045, 1f);
            }
        }
        if (consumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(RenderLayer.getDebugQuads());
        }
    }

    private static int tint(int color, float shade, float alpha) {
        int a = (int) (Math.max(0f, Math.min(1f, alpha)) * 255);
        int r = (int) (((color >> 16) & 0xFF) * shade);
        int g = (int) (((color >> 8) & 0xFF) * shade);
        int b = (int) ((color & 0xFF) * shade);
        return a << 24 | r << 16 | g << 8 | b;
    }

    /** Чем сильнее грань повёрнута к свету, тем она ярче: это и даёт объём. */
    private static float shade(Vec3d normal) {
        return (float) (0.45 + 0.55 * Math.max(0, normal.normalize().dotProduct(LIGHT)));
    }

    private static void vertex(Vec3d p, int color) {
        buffer.vertex(matrix, (float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z))
                .color(color);
    }

    private static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
        vertex(a, color);
        vertex(b, color);
        vertex(c, color);
        vertex(d, color);
    }

    /** Восьмигранный кристалл, крутится вокруг вертикальной оси. */
    private static void crystal(Vec3d center, double size, double angle, int color, float alpha) {
        Vec3d top = center.add(0, size * 1.5, 0);
        Vec3d bottom = center.add(0, -size * 1.5, 0);
        for (int i = 0; i < 4; i++) {
            Vec3d a = around(center, size, angle + i * Math.PI / 2, 0);
            Vec3d b = around(center, size, angle + (i + 1) * Math.PI / 2, 0);
            Vec3d side = a.add(b).multiply(0.5).subtract(center).normalize();
            quad(a, b, top, top, tint(color, shade(side.add(0, 0.7, 0)), alpha));
            quad(b, a, bottom, bottom, tint(color, shade(side.add(0, -0.7, 0)), alpha));
        }
    }

    private static Vec3d around(Vec3d center, double radius, double angle, double y) {
        return center.add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    private static void torus(Vec3d center, double radius, double tube, float alpha) {
        int segments = 48;
        int sides = 8;
        for (int i = 0; i < segments; i++) {
            double a1 = i * Math.PI * 2 / segments;
            double a2 = (i + 1) * Math.PI * 2 / segments;
            int color = Modules.color(i / (float) segments);
            for (int j = 0; j < sides; j++) {
                double b1 = j * Math.PI * 2 / sides;
                double b2 = (j + 1) * Math.PI * 2 / sides;
                double mid = (b1 + b2) / 2;
                Vec3d normal = new Vec3d(Math.cos(a1) * Math.cos(mid), Math.sin(mid), Math.sin(a1) * Math.cos(mid));
                quad(around(center, radius + Math.cos(b1) * tube, a1, Math.sin(b1) * tube),
                        around(center, radius + Math.cos(b1) * tube, a2, Math.sin(b1) * tube),
                        around(center, radius + Math.cos(b2) * tube, a2, Math.sin(b2) * tube),
                        around(center, radius + Math.cos(b2) * tube, a1, Math.sin(b2) * tube),
                        tint(color, shade(normal), alpha));
            }
        }
    }

    private static void hat(Vec3d base) {
        int segments = 40;
        Vec3d top = base.add(0, 0.38, 0);
        for (int i = 0; i < segments; i++) {
            double a1 = i * Math.PI * 2 / segments;
            double a2 = (i + 1) * Math.PI * 2 / segments;
            double mid = (a1 + a2) / 2;
            int color = tint(Modules.color(i / (float) segments),
                    shade(new Vec3d(Math.cos(mid), 1.4, Math.sin(mid))), 0.82f);
            quad(around(base, 0.62, a1, 0), around(base, 0.62, a2, 0), top, top, color);
        }
        torus(base, 0.62, 0.018, 1f);
    }
}
