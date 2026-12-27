package com.magma.visuals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.EntityHitResult;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Пока включён модуль "Мост для оверлея", раз в несколько тиков пишет снимок состояния
 * игрока в config/magmavisuals-state.json. Отдельное Windows-приложение Magma Overlay
 * читает этот файл, чтобы рисовать координаты, броню и прочее, не заглядывая в память игры.
 */
public final class BridgeWriter {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("magmavisuals-state.json");
    private static final Path TMP = FabricLoader.getInstance().getConfigDir().resolve("magmavisuals-state.json.tmp");
    private int ticks;

    public void tick(MinecraftClient client) {
        if (!Modules.BRIDGE.enabled) {
            return;
        }
        if (++ticks < 4) {
            return; // пишем примерно 5 раз в секунду, а не каждый тик
        }
        ticks = 0;
        ClientPlayerEntity player = client.player;
        if (player == null) {
            return;
        }
        try {
            write(build(client, player));
        } catch (IOException e) {
            System.err.println("[magmavisuals] Не удалось записать мост для оверлея: " + e);
        }
    }

    private JsonObject build(MinecraftClient client, ClientPlayerEntity player) {
        JsonObject root = new JsonObject();
        root.addProperty("updated", System.currentTimeMillis());
        root.addProperty("player", player.getGameProfile().getName());
        root.addProperty("x", player.getX());
        root.addProperty("y", player.getY());
        root.addProperty("z", player.getZ());
        root.addProperty("health", player.getHealth());
        root.addProperty("maxHealth", player.getMaxHealth());
        root.addProperty("fps", client.getCurrentFps());

        PlayerListEntry entry = player.networkHandler.getPlayerListEntry(player.getUuid());
        root.addProperty("ping", entry == null ? -1 : entry.getLatency());

        JsonArray armor = new JsonArray();
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getEquippedStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            JsonObject item = new JsonObject();
            item.addProperty("name", stack.getName().getString());
            float durability = stack.isDamageable()
                    ? 1f - (float) stack.getDamage() / stack.getMaxDamage() : 1f;
            item.addProperty("durability", durability);
            armor.add(item);
        }
        root.add("armor", armor);

        JsonArray effects = new JsonArray();
        for (StatusEffectInstance effect : player.getStatusEffects()) {
            JsonObject e = new JsonObject();
            e.addProperty("name", effect.getEffectType().value().getName().getString());
            e.addProperty("amplifier", effect.getAmplifier());
            e.addProperty("infinite", effect.isInfinite());
            e.addProperty("seconds", effect.getDuration() / 20);
            effects.add(e);
        }
        root.add("effects", effects);

        if (client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living && !living.isInvisible()) {
            JsonObject target = new JsonObject();
            target.addProperty("name", living.getName().getString());
            target.addProperty("health", living.getHealth());
            target.addProperty("maxHealth", living.getMaxHealth());
            target.addProperty("distance", player.distanceTo(living));
            root.add("target", target);
        }

        JsonArray enabled = new JsonArray();
        for (Module m : Modules.ALL) {
            if (m.enabled) {
                enabled.add(m.name);
            }
        }
        root.add("enabledModules", enabled);
        root.addProperty("theme", Modules.theme);
        return root;
    }

    /** Пишем во временный файл и переименовываем, чтобы оверлей не прочитал файл наполовину. */
    private void write(JsonObject root) throws IOException {
        try (Writer writer = Files.newBufferedWriter(TMP, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            writer.write(root.toString());
        }
        Files.move(TMP, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }
}
