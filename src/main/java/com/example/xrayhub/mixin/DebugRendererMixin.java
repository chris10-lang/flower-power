package com.example.xrayhub.mixin;

import com.example.xrayhub.EspRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the boxes and tracers every frame. */
@Mixin(DebugRenderer.class)
public class DebugRendererMixin {
    @Inject(method = "emitGizmos", at = @At("HEAD"))
    private void xrayhub$esp(Frustum frustum, double x, double y, double z, float partialTick, CallbackInfo ci) {
        EspRenderer.draw(x, y, z, partialTick);
    }
}
