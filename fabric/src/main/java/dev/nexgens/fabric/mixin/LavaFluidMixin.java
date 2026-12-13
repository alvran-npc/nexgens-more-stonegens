package dev.nexgens.fabric.mixin;

import dev.nexgens.fabric.GeneratorHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Covers the downward lava-flow interaction that creates stone in a water block. */
@Mixin(LavaFluid.class)
abstract class LavaFluidMixin {
    @Redirect(
            method = "spreadTo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
            )
    )
    private boolean nexgens$replaceDownwardStone(LevelAccessor level, BlockPos pos, BlockState proposedState, int flags) {
        if (level instanceof net.minecraft.world.level.Level world) {
            BlockState finalState = GeneratorHooks.transform(world, pos, world.getBlockState(pos), proposedState);
            return level.setBlock(pos, finalState, flags);
        }
        return level.setBlock(pos, proposedState, flags);
    }
}
