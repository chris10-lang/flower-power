package com.example.xrayhub.mixin;

import com.example.xrayhub.XrayState;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Full brightness, so buried ores are not black. */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Inject(method = "getLightColor", at = @At("HEAD"), cancellable = true)
    private static void xrayhub$fullBright(CallbackInfoReturnable<Integer> cir) {
        if (XrayState.isEnabled()) cir.setReturnValue(0xF000F0);
    }
}
