package com.example.xrayhub.mixin;

import com.example.xrayhub.XrayState;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** While building chunk meshes, treat every unselected block as air. */
@Mixin(SectionCompiler.class)
public class SectionCompilerMixin {
    @Redirect(method = "compile", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState xrayhub$hide(RenderSectionRegion region, BlockPos pos) {
        BlockState state = region.getBlockState(pos);
        if (XrayState.isEnabled() && !XrayState.isSelected(state)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }
}
