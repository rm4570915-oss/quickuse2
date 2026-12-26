package com.example.visuals;

import com.example.visuals.Config.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayDeque;
import java.util.Locale;

/** Всё, что рисуется поверх экрана. */
public final class Hud {
    private static final int BG = 0xA0101018;

    private static LivingEntity target;
    private static long targetSeen;
    private static float shownHealth;

    private Hud() {
    }

    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) {
            return;
        }
        if (Config.on(Feature.COMPASS)) {
            compass(context, client);
        }
        if (Config.on(Feature.WATERMARK)) {
            watermark(context, client);
        }
        if (Config.on(Feature.TARGET)) {
            targetCard(context, client);
        }
        if (Config.on(Feature.KEYS)) {
            keys(context, client);
        }
        if (Config.on(Feature.ARMOR)) {
            armor(context, client);
        }
        if (Config.on(Feature.EFFECTS)) {
            effects(context, client);
        }
        if (Config.on(Feature.COUNTERS)) {
            counters(context, client);
        }
        if (Config.on(Feature.CPS)) {
            cps(context, client);
        }
        if (Config.on(Feature.DURABILITY)) {
            durability(context, client);
        }
    }

    private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();

    public static void click() {
        CLICKS.add(System.currentTimeMillis());
    }

    private static void cps(DrawContext context, MinecraftClient client) {
        long limit = System.currentTimeMillis() - 1000;
        while (!CLICKS.isEmpty() && CLICKS.peek() < limit) {
            CLICKS.poll();
        }
        panel(context, 4, 48, 48, 16);
        context.drawTextWithShadow(client.textRenderer, "CPS " + CLICKS.size(), 10, 53, 0xFFFFFFFF);
    }

    private static void effects(DrawContext context, MinecraftClient client) {
        int y = 60;
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfinite() ? "∞"
                    : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
            String text = effect.getEffectType().value().getName().getString()
                    + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "") + "  " + time;
            int w = client.textRenderer.getWidth(text) + 12;
            int x = context.getScaledWindowWidth() - w - 4;
            panel(context, x, y, w, 16);
            // Красным, когда эффект вот-вот закончится
            int color = !effect.isInfinite() && seconds < 10 ? 0xFFFF5555 : 0xFFFFFFFF;
            context.drawTextWithShadow(client.textRenderer, text, x + 6, y + 5, color);
            y += 18;
        }
    }

    private static void counters(DrawContext context, MinecraftClient client) {
        int x = context.getScaledWindowWidth() / 2 - 180;
        int y = context.getScaledWindowHeight() - 20;
        for (Item item : new Item[]{Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE,
                Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL}) {
            int count = client.player.getInventory().count(item);
            if (count == 0) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            context.drawItem(stack, x, y);
            // Заодно показывает перезарядку предмета
            context.drawStackOverlay(client.textRenderer, stack, x, y, String.valueOf(count));
            x += 20;
        }
    }

    private static void durability(DrawContext context, MinecraftClient client) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (!stack.isDamageable() || stack.getMaxDamage() - stack.getDamage() > stack.getMaxDamage() / 10) {
                continue;
            }
            context.drawCenteredTextWithShadow(client.textRenderer,
                    "Скоро сломается: " + stack.getName().getString(),
                    context.getScaledWindowWidth() / 2, context.getScaledWindowHeight() / 2 - 40, 0xFFFF5555);
            return;
        }
    }

    private static void compass(DrawContext context, MinecraftClient client) {
        String[] names = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
        int center = context.getScaledWindowWidth() / 2;
        panel(context, center - 80, 4, 160, 18);
        float yaw = client.player.getYaw();
        for (int i = 0; i < 8; i++) {
            float diff = MathHelper.wrapDegrees(i * 45 - yaw);
            if (Math.abs(diff) > 70) {
                continue;
            }
            int color = Math.abs(diff) < 12 ? 0xFF000000 | Config.rgb(0) : 0xFFB0B0C0;
            context.drawCenteredTextWithShadow(client.textRenderer, names[i], center + Math.round(diff), 10, color);
        }
    }

    private static void panel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, BG);
        // Цветная полоска сверху
        for (int i = 0; i < w; i++) {
            context.fill(x + i, y, x + i + 1, y + 1, 0xFF000000 | Config.rgb(i / 300f));
        }
    }

    private static void watermark(DrawContext context, MinecraftClient client) {
        TextRenderer font = client.textRenderer;
        PlayerListEntry entry = client.player.networkHandler.getPlayerListEntry(client.player.getUuid());
        String info = "FPS " + client.getCurrentFps() + "  |  " + (entry == null ? 0 : entry.getLatency()) + " ms";
        String pos = String.format(Locale.ROOT, "XYZ %.1f %.1f %.1f",
                client.player.getX(), client.player.getY(), client.player.getZ());
        int w = Math.max(font.getWidth(info), font.getWidth(pos)) + 12;
        panel(context, 4, 4, w, 40);

        String title = "VISUALS";
        int x = 10;
        for (int i = 0; i < title.length(); i++) {
            String letter = title.substring(i, i + 1);
            context.drawTextWithShadow(font, letter, x, 9, 0xFF000000 | Config.rgb(i * 0.05f));
            x += font.getWidth(letter);
        }
        context.drawTextWithShadow(font, info, 10, 21, 0xFFFFFFFF);
        context.drawTextWithShadow(font, pos, 10, 31, 0xFFB0B0C0);
    }

    private static void targetCard(DrawContext context, MinecraftClient client) {
        long now = System.currentTimeMillis();
        if (client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living && !living.isInvisible()) {
            if (living != target) {
                shownHealth = living.getHealth();
            }
            target = living;
            targetSeen = now;
        }
        if (target == null || now - targetSeen > 1500 || !target.isAlive()
                || target.getWorld() != client.world) {
            target = null;
            return;
        }

        int x = context.getScaledWindowWidth() / 2 + 16;
        int y = context.getScaledWindowHeight() / 2 + 8;
        panel(context, x, y, 130, 36);
        context.drawTextWithShadow(client.textRenderer, target.getName(), x + 6, y + 6, 0xFFFFFFFF);
        context.drawTextWithShadow(client.textRenderer,
                String.format(Locale.ROOT, "%.1f HP  %.1f м", target.getHealth(), client.player.distanceTo(target)),
                x + 6, y + 17, 0xFFB0B0C0);

        shownHealth += (target.getHealth() - shownHealth) * 0.08f; // плавная полоска
        float part = Math.max(0f, Math.min(1f, shownHealth / target.getMaxHealth()));
        context.fill(x + 6, y + 29, x + 124, y + 32, 0xFF303040);
        context.fill(x + 6, y + 29, x + 6 + (int) (118 * part), y + 32, 0xFF000000 | Config.rgb(0));
    }

    private static void keys(DrawContext context, MinecraftClient client) {
        int y = context.getScaledWindowHeight() / 2 - 30;
        var o = client.options;
        key(context, client, "W", o.forwardKey, 26, y, 20);
        key(context, client, "A", o.leftKey, 4, y + 22, 20);
        key(context, client, "S", o.backKey, 26, y + 22, 20);
        key(context, client, "D", o.rightKey, 48, y + 22, 20);
        key(context, client, "ЛКМ", o.attackKey, 4, y + 44, 31);
        key(context, client, "ПКМ", o.useKey, 37, y + 44, 31);
        key(context, client, "ПРОБЕЛ", o.jumpKey, 4, y + 66, 64);
    }

    private static void key(DrawContext context, MinecraftClient client, String label,
                            KeyBinding binding, int x, int y, int w) {
        boolean down = binding.isPressed();
        context.fill(x, y, x + w, y + 20, down ? 0xD0000000 | Config.rgb(x / 300f) : BG);
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + w / 2, y + 6, 0xFFFFFFFF);
    }

    private static void armor(DrawContext context, MinecraftClient client) {
        int x = context.getScaledWindowWidth() / 2 + 96;
        int y = context.getScaledWindowHeight() - 20;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            context.drawItem(stack, x, y);
            context.drawStackOverlay(client.textRenderer, stack, x, y);
            x += 18;
        }
    }

    /** Прицел: вращающиеся точки, при заряде удара круг замыкается. */
    public static void crosshair(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }
        int cx = context.getScaledWindowWidth() / 2;
        int cy = context.getScaledWindowHeight() / 2;
        float charge = client.player.getAttackCooldownProgress(0f);
        double spin = (System.currentTimeMillis() % 3000L) / 3000.0 * Math.PI * 2;
        context.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
        int dots = (int) (24 * charge);
        for (int i = 0; i < dots; i++) {
            double a = spin + i * Math.PI * 2 / 24;
            int x = cx + (int) Math.round(Math.cos(a) * 7);
            int y = cy + (int) Math.round(Math.sin(a) * 7);
            context.fill(x, y, x + 1, y + 1, 0xFF000000 | Config.rgb(i / 24f));
        }
    }
}
