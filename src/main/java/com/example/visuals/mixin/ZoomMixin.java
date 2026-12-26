package com.example.visuals.mixin;

import com.example.visuals.Zoom;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void visuals$zoom(Camera camera, float tickDelta, boolean changingFov,
                              CallbackInfoReturnable<Float> cir) {
        if (changingFov) {
            cir.setReturnValue(cir.getReturnValue() * Zoom.factor());
        }
    }
}
