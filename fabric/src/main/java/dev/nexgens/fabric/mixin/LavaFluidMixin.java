package dev.nexgens.fabric.mixin;

import dev.nexgens.fabric.GeneratorHooks;
import dev.nexgens.fabric.NexGensLevelUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Covers the downward lava-flow conversion that replaces water with stone.
 * The final-state hook also safely no-ops for ordinary lava spreading.
 */
@Mixin(LavaFluid.class)
abstract class LavaFluidMixin {
    @Inject(method = "spreadTo", at = @At("RETURN"))
    private void nexgens$replaceDownwardStone(
            LevelAccessor level, BlockPos pos, BlockState targetState,
            Direction direction, FluidState fluidState, CallbackInfo callback
    ) {
        if (!(level instanceof Level world) || NexGensLevelUtil.isClientSide(world)) return;

        BlockState vanillaResult = world.getBlockState(pos);
        BlockState generatedResult = GeneratorHooks.transform(world, pos, targetState, vanillaResult);
        if (!generatedResult.equals(vanillaResult)) {
            world.setBlockAndUpdate(pos, generatedResult);
        }
    }
}
