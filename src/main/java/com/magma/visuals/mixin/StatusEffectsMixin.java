package com.magma.visuals.mixin;

import com.magma.visuals.Modules;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Пока включена своя панель зелий, ванильные значки эффектов скрыты. */
@Mixin(InGameHud.class)
public class StatusEffectsMixin {
    @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true)
    private void magma$hideEffects(DrawContext context, RenderTickCounter counter, CallbackInfo ci) {
        if (Modules.POTIONS.enabled) {
            ci.cancel();
        }
    }
}
