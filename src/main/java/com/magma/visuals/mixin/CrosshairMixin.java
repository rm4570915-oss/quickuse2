package com.magma.visuals.mixin;

import com.magma.visuals.Modules;
import com.magma.visuals.Hud;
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
    private void magma$crosshair(DrawContext context, RenderTickCounter counter, CallbackInfo ci) {
        if (Modules.CROSSHAIR.enabled
                && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
            Hud.crosshair(context);
            ci.cancel();
        }
    }
}
