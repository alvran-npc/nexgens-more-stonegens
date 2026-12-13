package dev.nexgens.fabric.mixin;

import dev.nexgens.fabric.GeneratorHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Intercepts vanilla lava/water and lava/blue-ice block replacement. */
@Mixin(LiquidBlock.class)
abstract class LiquidBlockMixin {
    @Redirect(
            method = "shouldSpreadLiquid",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"
            )
    )
    private boolean nexgens$replaceFluidGeneratedBlock(Level level, BlockPos pos, BlockState proposedState) {
        BlockState originalState = level.getBlockState(pos);
        BlockState finalState = GeneratorHooks.transform(level, pos, originalState, proposedState);
        return level.setBlockAndUpdate(pos, finalState);
    }
}
