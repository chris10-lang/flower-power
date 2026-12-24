package com.example.xrayhub.mixin;

import com.example.xrayhub.XrayState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Draw faces of selected blocks even when a hidden block is touching them. */
@Mixin(Block.class)
public class BlockMixin {
    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private static void xrayhub$showFace(BlockState state, BlockState neighbor, Direction face,
                                         CallbackInfoReturnable<Boolean> cir) {
        if (XrayState.isEnabled() && XrayState.isSelected(state) && !XrayState.isSelected(neighbor)) {
            cir.setReturnValue(true);
        }
    }
}
