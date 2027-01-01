package com.magma.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class MagmaClient implements ClientModInitializer {
    private final Set<Module> held = new HashSet<>();
    private KeyBinding menuKey;

    @Override
    public void onInitializeClient() {
        Modules.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Меню Magma Visuals",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Magma Visuals"));
        HudRenderCallback.EVENT.register((context, counter) -> Hud.render(context));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Effects::render);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (player instanceof ClientPlayerEntity self && world instanceof ClientWorld clientWorld
                    && !player.isSpectator()) {
                Effects.attack(self, clientWorld, entity);
            }
            return ActionResult.PASS;
        });
    }

    private void tick(MinecraftClient client) {
        while (menuKey.wasPressed()) {
            client.setScreen(new MenuScreen());
        }
        // Клавиши модулей; зум работает, пока клавиша удерживается
        for (Module m : Modules.ALL) {
            boolean down = m.key >= 0 && client.currentScreen == null
                    && InputUtil.isKeyPressed(client.getWindow().getHandle(), m.key);
            if (m == Modules.ZOOM) {
                Zoom.held = down;
            } else if (down && !held.contains(m)) {
                m.toggle();
            }
            if (down) {
                held.add(m);
            } else {
                held.remove(m);
            }
        }
        Effects.tick(client);
    }
}
