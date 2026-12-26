package com.example.visuals.mixin;

import com.example.visuals.Config;
import com.example.visuals.Hud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class CrosshairMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void visuals$crosshair(DrawContext context, RenderTickCounter counter, CallbackInfo ci) {
        if (Config.on(Config.Feature.CROSSHAIR)
                && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
            Hud.crosshair(context);
            ci.cancel();
        }
    }
}
