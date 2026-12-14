package dev.nexgens.fabric.mixin;

import dev.nexgens.fabric.GeneratorHooks;
import dev.nexgens.fabric.NexGensLevelUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Handles the adjacent-fluid conversions performed by LiquidBlock itself:
 * flowing-lava cobblestone, source-lava obsidian, and basalt generation.
 * The hook runs after vanilla decides and writes the result, so the mixin does
 * not depend on the owner of the LevelWriter method used by a particular build.
 */
@Mixin(LiquidBlock.class)
abstract class LiquidBlockMixin {
    @Inject(method = "shouldSpreadLiquid", at = @At("RETURN"))
    private void nexgens$replaceNeighborGeneratedBlock(
            Level level, BlockPos pos, BlockState state,
            CallbackInfoReturnable<Boolean> callback
    ) {
        if (NexGensLevelUtil.isClientSide(level)) return;

        BlockState vanillaResult = level.getBlockState(pos);
        BlockState generatedResult = GeneratorHooks.transform(level, pos, state, vanillaResult);
        if (!generatedResult.equals(vanillaResult)) {
            level.setBlockAndUpdate(pos, generatedResult);
        }
    }
}
