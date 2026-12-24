package com.example.xrayhub.mixin;

import com.example.xrayhub.XrayState;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No corner shadows while X-ray is on. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "useAmbientOcclusion", at = @At("HEAD"), cancellable = true)
    private static void xrayhub$noShadows(CallbackInfoReturnable<Boolean> cir) {
        if (XrayState.isEnabled()) cir.setReturnValue(false);
    }
}
