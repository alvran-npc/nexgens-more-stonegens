package dev.nexgens.neoforge;

import dev.nexgens.common.AutoGeneratorType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import com.mojang.serialization.MapCodec;
import java.util.List;

/** Fixed-purpose Auto Generator block. The visual core is determined by its generator type. */
public final class AutoGenBlock extends BaseEntityBlock {
    private final AutoGeneratorType generatorType;

    public AutoGenBlock(BlockBehaviour.Properties properties, AutoGeneratorType generatorType) {
        super(properties);
        this.generatorType = generatorType;
        registerDefaultState(stateDefinition.any().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);
    }

    public AutoGeneratorType generatorType() { return generatorType; }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
        return net.minecraft.world.level.block.RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AutoGenBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type
    ) {
        if (level.isClientSide() || type != NexGensNeoForge.AUTO_BE_TYPE.get()) return null;
        @SuppressWarnings("unchecked")
        BlockEntityTicker<T> ticker = (BlockEntityTicker<T>) (BlockEntityTicker<AutoGenBlockEntity>) AutoGenBlockEntity::serverTick;
        return ticker;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        return openGenerator(level, pos, player);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                          BlockPos pos, Player player,
                                          net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = openGenerator(level, pos, player);
        if (result == InteractionResult.SUCCESS) return InteractionResult.SUCCESS.withoutItem();
        if (result == InteractionResult.SUCCESS_SERVER) return InteractionResult.SUCCESS_SERVER.withoutItem();
        if (result == InteractionResult.CONSUME) return InteractionResult.CONSUME.withoutItem();
        return result;
    }


    private InteractionResult openGenerator(Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof AutoGenBlockEntity generator)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            if (!generator.canAccess(player)) {
                player.displayClientMessage(Component.literal("You cannot access this generator."), true);
                return InteractionResult.CONSUME;
            }
            generator.openDashboard(player);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        if (level.getBlockEntity(pos) instanceof AutoGenBlockEntity generator) {
            CompoundTag saved = NexGensGeneratorItemData.read(stack);
            if (!saved.isEmpty()) {
                generator.applyPortableData(
                        NexGensGeneratorItemData.string(saved, "Mode", "COBBLE"), null, null,
                        NexGensGeneratorItemData.decimal(saved, "Heat", 0.0),
                        NexGensGeneratorItemData.integer(saved, "OverheatTicks", 0));
            }
            // The player who places the machine owns it, even if the item was mined from someone else.
            if (placer instanceof Player player) generator.setOwner(player);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel level,
                                                BlockPos pos, boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof AutoGenBlockEntity generator) {
            generator.spillContents(level);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack drop = new ItemStack(NexGensNeoForge.itemFor(this));
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (entity instanceof AutoGenBlockEntity generator) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Mode", generator.mode().name());
            tag.putDouble("Heat", generator.heat());
            tag.putInt("OverheatTicks", generator.overheatTicksRemaining());
            NexGensGeneratorItemData.write(drop, tag);
        }
        return List.of(drop);
    }
}
