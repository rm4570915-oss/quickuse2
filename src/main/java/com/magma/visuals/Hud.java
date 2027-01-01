package com.magma.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Элементы на экране. Перетаскиваются мышью, пока открыт чат. */
public final class Hud {
    private static final int BG = 0xE6181B29;
    private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();

    private static String message = "";
    private static long messageTime;
    private static LivingEntity target;
    private static long targetSeen;
    private static float shownHealth;
    private static LivingEntity lastShown;

    private static Module dragging;
    private static int dragX;
    private static int dragY;
    private static boolean wasDown;

    private Hud() {
    }

    public static void notify(String text) {
        message = text;
        messageTime = System.currentTimeMillis();
    }

    public static void click() {
        CLICKS.add(System.currentTimeMillis());
    }

    private interface Painter {
        void paint(int x, int y);
    }

    /** Ставит элемент на сохранённое место (или место по умолчанию) и рисует его. */
    private static void place(Module m, int defX, int defY, int w, int h, Painter painter) {
        MinecraftClient client = MinecraftClient.getInstance();
        int x = m.x < 0 ? defX : m.x;
        int y = m.y < 0 ? defY : m.y;
        m.w = w;
        m.h = h;
        x = MathHelper.clamp(x, 0, Math.max(0, client.getWindow().getScaledWidth() - w));
        y = MathHelper.clamp(y, 0, Math.max(0, client.getWindow().getScaledHeight() - h));
        painter.paint(x, y);
        if (client.currentScreen instanceof ChatScreen) {
            drag(client, m, x, y);
        }
    }

    private static void drag(MinecraftClient client, Module m, int x, int y) {
        boolean down = GLFW.glfwGetMouseButton(client.getWindow().getHandle(),
                GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        int mx = (int) (client.mouse.getX() * client.getWindow().getScaledWidth() / client.getWindow().getWidth());
        int my = (int) (client.mouse.getY() * client.getWindow().getScaledHeight() / client.getWindow().getHeight());
        if (down && !wasDown && dragging == null && mx >= x && mx < x + m.w && my >= y && my < y + m.h) {
            dragging = m;
            dragX = mx - x;
            dragY = my - y;
        }
        if (dragging == m) {
            if (down) {
                m.x = Math.max(0, mx - dragX);
                m.y = Math.max(0, my - dragY);
            } else {
                dragging = null;
                Modules.save();
            }
        }
    }

    private static void panel(DrawContext c, int x, int y, int w, int h) {
        Draw.slab(c, x, y, w, h, 7, BG, 3);
        Draw.round(c, x + 2, y + 5, 2, h - 10, 1, Modules.color(y / 300f));
    }

    public static void render(DrawContext c) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) {
            return;
        }
        int sw = c.getScaledWindowWidth();
        int sh = c.getScaledWindowHeight();

        if (Modules.ISLAND.enabled) {
            island(c, sw);
        }
        if (Modules.WATERMARK.enabled) {
            watermark(c, client);
        }
        if (Modules.INVENTORY.enabled) {
            inventory(c, client, sw, sh);
        }
        if (Modules.COORDS.enabled) {
            String pos = String.format(Locale.ROOT, "XYZ %.0f %.0f %.0f",
                    client.player.getX(), client.player.getY(), client.player.getZ());
            simple(c, Modules.COORDS, 4, 45, pos);
        }
        if (Modules.CPS.enabled) {
            long limit = System.currentTimeMillis() - 1000;
            while (!CLICKS.isEmpty() && CLICKS.peek() < limit) {
                CLICKS.poll();
            }
            simple(c, Modules.CPS, 4, 69, "CPS " + CLICKS.size());
        }
        if (Modules.TARGET.enabled) {
            target(c, client, sw, sh);
        }
        if (Modules.POTIONS.enabled) {
            potions(c, client, sw);
        }
        if (Modules.ARMOR.enabled) {
            armor(c, client, sw, sh);
        }
        if (Modules.ITEMS.enabled) {
            items(c, client, sw, sh);
        }
        if (Modules.KEYS.enabled) {
            place(Modules.KEYS, 4, sh / 2 - 40, 64, 86, (x, y) -> {
                var o = client.options;
                key(c, "W", o.forwardKey, x + 22, y, 20);
                key(c, "A", o.leftKey, x, y + 22, 20);
                key(c, "S", o.backKey, x + 22, y + 22, 20);
                key(c, "D", o.rightKey, x + 44, y + 22, 20);
                key(c, "ЛКМ", o.attackKey, x, y + 44, 31);
                key(c, "ПКМ", o.useKey, x + 33, y + 44, 31);
                key(c, "—", o.jumpKey, x, y + 66, 64);
            });
        }
        if (Modules.COMPASS.enabled) {
            compass(c, client, sw);
        }
        if (Modules.DURABILITY.enabled) {
            durability(c, client, sw, sh);
        }
        wasDown = GLFW.glfwGetMouseButton(client.getWindow().getHandle(),
                GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
    }

    private static int chipWidth(String text) {
        return Draw.width(text) + 20;
    }

    /** Плашка с цветной точкой. */
    private static int chip(DrawContext c, int x, int y, String text) {
        int w = chipWidth(text);
        Draw.slab(c, x, y, w, 15, 5, BG, 2);
        Draw.round(c, x + 6, y + 6, 4, 4, 2, Modules.color(x / 400f));
        Draw.text(c, text, x + 14, y + 4, 0xFFFFFFFF);
        return w + 3;
    }

    private static void watermark(DrawContext c, MinecraftClient client) {
        PlayerListEntry entry = client.player.networkHandler.getPlayerListEntry(client.player.getUuid());
        String[] first = {"Magma", client.getCurrentFps() + " Fps",
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                client.player.getName().getString()};
        double dx = client.player.getX() - client.player.prevX;
        double dz = client.player.getZ() - client.player.prevZ;
        String[] second = {(entry == null ? 0 : entry.getLatency()) + " ms",
                String.format(Locale.ROOT, "%.2f BPS", Math.sqrt(dx * dx + dz * dz) * 20)};
        int w = 0;
        for (String text : first) {
            w += chipWidth(text) + 3;
        }
        place(Modules.WATERMARK, 4, 4, w, 33, (x, y) -> {
            int cx = x;
            for (String text : first) {
                cx += chip(c, cx, y, text);
            }
            cx = x;
            for (String text : second) {
                cx += chip(c, cx, y + 18, text);
            }
        });
    }

    private static void inventory(DrawContext c, MinecraftClient client, int sw, int sh) {
        place(Modules.INVENTORY, sw - 174, sh / 2 + 20, 170, 74, (x, y) -> {
            panel(c, x, y, 170, 74);
            Draw.text(c, "Инвентарь", x + 8, y + 5, 0xFFFFFFFF);
            for (int i = 0; i < 27; i++) {
                int sx = x + 4 + (i % 9) * 18;
                int sy = y + 17 + (i / 9) * 18;
                Draw.round(c, sx, sy, 17, 17, 3, 0x40FFFFFF);
                ItemStack stack = client.player.getInventory().getStack(9 + i);
                c.drawItem(stack, sx, sy);
                c.drawStackOverlay(client.textRenderer, stack, sx, sy);
            }
        });
    }

    private static void simple(DrawContext c, Module m, int defX, int defY, String text) {
        int w = Draw.width(text) + 16;
        place(m, defX, defY, w, 17, (x, y) -> {
            panel(c, x, y, w, 17);
            Draw.text(c, text, x + 8, y + 5, 0xFFFFFFFF);
        });
    }

    private static void island(DrawContext c, int sw) {
        boolean showMessage = System.currentTimeMillis() - messageTime < 2000;
        String format = Modules.ISLAND.settings.get(0).on() ? "HH:mm:ss" : "HH:mm";
        String text = showMessage ? message : LocalTime.now().format(DateTimeFormatter.ofPattern(format));
        int w = Math.round(Anim.to("hud.island", Draw.width(text) + 28, 12f));
        place(Modules.ISLAND, (sw - w) / 2, 4, w, 16, (x, y) -> {
            Draw.slab(c, x, y, w, 16, 8, 0xF0181B29, 2);
            Draw.round(c, x + 7, y + 5, 6, 6, 3, Modules.color(0));
            c.enableScissor(x, y, x + w - 6, y + 16);
            Draw.text(c, text, x + 19, y + 4, 0xFFFFFFFF);
            c.disableScissor();
        });
    }

    private static void target(DrawContext c, MinecraftClient client, int sw, int sh) {
        long now = System.currentTimeMillis();
        if (client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living && !living.isInvisible()) {
            if (living != target) {
                shownHealth = living.getHealth();
            }
            target = living;
            targetSeen = now;
        }
        if (target != null && (now - targetSeen > 1500 || !target.isAlive() || target.getWorld() != client.world)) {
            target = null;
        }
        // В чате показываем себя, чтобы элемент можно было передвинуть
        LivingEntity shown = target != null ? target
                : client.currentScreen instanceof ChatScreen ? client.player : null;
        if (shown != null) {
            lastShown = shown;
        }
        float appear = Anim.to("hud.target", shown != null ? 1f : 0f, 12f, 0f);
        if (appear < 0.05f || lastShown == null || lastShown.getWorld() != client.world) {
            return;
        }
        LivingEntity drawn = lastShown;
        place(Modules.TARGET, sw / 2 + 16, sh / 2 + 10, 134, 38, (x, y) -> {
            float scale = 0.6f + 0.4f * appear;
            c.getMatrices().push();
            c.getMatrices().translate(x + 67, y + 19, 0);
            c.getMatrices().scale(scale, scale, 1f);
            c.getMatrices().translate(-x - 67, -y - 19, 0);
            panel(c, x, y, 134, 38);
            Draw.text(c, drawn.getName().getString(), x + 8, y + 6, 0xFFFFFFFF);
            String info = String.format(Locale.ROOT, "%.1f HP", drawn.getHealth());
            if (Modules.TARGET.settings.get(0).on()) {
                info += String.format(Locale.ROOT, "  %.1f м", client.player.distanceTo(drawn));
            }
            Draw.small(c, info, x + 8, y + 18, 0xFFB8AAA6);
            shownHealth += (drawn.getHealth() - shownHealth) * 0.08f;
            float part = MathHelper.clamp(shownHealth / drawn.getMaxHealth(), 0f, 1f);
            Draw.round(c, x + 8, y + 28, 118, 5, 2, 0xFF342A2C);
            Draw.round(c, x + 8, y + 28, (int) (118 * part), 5, 2, Modules.color(0));
            c.getMatrices().pop();
        });
    }

    private static void potions(DrawContext c, MinecraftClient client, int sw) {
        List<String> lines = new ArrayList<>();
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfinite() ? "∞"
                    : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
            lines.add(effect.getEffectType().value().getName().getString()
                    + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "") + "  " + time);
        }
        if (lines.isEmpty() && !(client.currentScreen instanceof ChatScreen)) {
            return;
        }
        int w = 80;
        for (String line : lines) {
            w = Math.max(w, Draw.width(line) + 16);
        }
        int width = w;
        int h = Math.round(Anim.to("hud.potions", 18 + lines.size() * 11, 12f, 18));
        place(Modules.POTIONS, sw - width - 4, 60, width, h, (x, y) -> {
            panel(c, x, y, width, h);
            Draw.gradient(c, "Зелья", x + 8, y + 5);
            c.enableScissor(x, y, x + width, y + h);
            for (int i = 0; i < lines.size(); i++) {
                Draw.text(c, lines.get(i), x + 8, y + 17 + i * 11, 0xFFFFFFFF);
            }
            c.disableScissor();
        });
    }

    private static void armor(DrawContext c, MinecraftClient client, int sw, int sh) {
        place(Modules.ARMOR, sw / 2 + 96, sh - 20, 72, 18, (x, y) -> {
            int i = 0;
            for (EquipmentSlot slot : new EquipmentSlot[]{
                    EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = client.player.getEquippedStack(slot);
                c.drawItem(stack, x + i * 18, y);
                c.drawStackOverlay(client.textRenderer, stack, x + i * 18, y);
                i++;
            }
        });
    }

    private static void items(DrawContext c, MinecraftClient client, int sw, int sh) {
        place(Modules.ITEMS, sw / 2 - 196, sh - 20, 72, 18, (x, y) -> {
            int i = 0;
            for (Item item : new Item[]{Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE,
                    Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL}) {
                int count = client.player.getInventory().count(item);
                if (count > 0) {
                    ItemStack stack = new ItemStack(item);
                    c.drawItem(stack, x + i * 18, y);
                    c.drawStackOverlay(client.textRenderer, stack, x + i * 18, y, String.valueOf(count));
                }
                i++;
            }
        });
    }

    private static void key(DrawContext c, String label, KeyBinding binding, int x, int y, int w) {
        float press = Anim.to("hud.key." + label, binding.isPressed() ? 1f : 0f, 18f);
        // нажатая клавиша уходит вниз, как настоящая
        int sink = Math.round(press * 3);
        Draw.slab(c, x, y + sink - 1, w, 19, 4, Anim.mix(BG, Modules.color(x / 300f), press), 3 - sink);
        Draw.text(c, label, x + (w - Draw.width(label)) / 2, y + 5 + sink, 0xFFFFFFFF);
    }

    private static void compass(DrawContext c, MinecraftClient client, int sw) {
        String[] names = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
        place(Modules.COMPASS, sw / 2 - 80, 24, 160, 18, (x, y) -> {
            panel(c, x, y, 160, 18);
            for (int i = 0; i < 8; i++) {
                float diff = MathHelper.wrapDegrees(i * 45 - client.player.getYaw());
                if (Math.abs(diff) <= 68) {
                    Draw.text(c, names[i], x + 80 + Math.round(diff) - Draw.width(names[i]) / 2, y + 5,
                            Math.abs(diff) < 12 ? Modules.color(0) : 0xFFB8AAA6);
                }
            }
        });
    }

    private static void durability(DrawContext c, MinecraftClient client, int sw, int sh) {
        float limit = Modules.DURABILITY.value(0) / 100f;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() <= stack.getMaxDamage() * limit) {
                String text = "Скоро сломается: " + stack.getName().getString();
                Draw.text(c, text, (sw - Draw.width(text)) / 2, sh / 2 - 40, 0xFFFF5555);
                return;
            }
        }
    }

    public static void crosshair(DrawContext c) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }
        int cx = c.getScaledWindowWidth() / 2;
        int cy = c.getScaledWindowHeight() / 2;
        float radius = Modules.CROSSHAIR.value(0);
        double spin = (System.currentTimeMillis() % 3000L) / 3000.0 * Math.PI * 2;
        c.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
        int dots = (int) (32 * client.player.getAttackCooldownProgress(0f));
        for (int i = 0; i < dots; i++) {
            double a = spin + i * Math.PI * 2 / 32;
            int x = cx + (int) Math.round(Math.cos(a) * radius);
            int y = cy + (int) Math.round(Math.sin(a) * radius);
            c.fill(x, y, x + 1, y + 1, Modules.color(i / 32f));
        }
    }
}
