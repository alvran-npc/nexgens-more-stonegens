package dev.nexgens.neoforge;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** A virtual mob-loot generator. It never spawns entities into the world. */
public final class SmartSpawnerBlock extends BaseEntityBlock {
    public SmartSpawnerBlock(BlockBehaviour.Properties properties) { super(properties); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return MapCodec.unit(this); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SmartSpawnerBlockEntity(pos, state); }

    /** BaseEntityBlock defaults to INVISIBLE, which hid the cage model once the block was placed. */
    @Override
    protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
        return net.minecraft.world.level.block.RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != NexGensNeoForge.SMART_SPAWNER_BE_TYPE.get()) return null;
        @SuppressWarnings("unchecked")
        BlockEntityTicker<T> ticker = (BlockEntityTicker<T>) (BlockEntityTicker<SmartSpawnerBlockEntityCore>) SmartSpawnerBlockEntityCore::serverTick;
        return ticker;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SmartSpawnerBlockEntityCore spawner)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            if (!spawner.canAccess(player)) {
                player.displayClientMessage(Component.literal("You cannot access this Smart Spawner."), true);
                return InteractionResult.CONSUME;
            }
            spawner.openMainMenu(player);
        }
        return NexGensInteractionResults.sidedSuccess(level.isClientSide());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof SmartSpawnerBlockEntity spawner) {
            // Restore mob type, stack count, owner, storage, pending drops and stored XP
            // from the portable Smart Spawner item on both supported compatibility bands.
            net.minecraft.nbt.CompoundTag portable = NexGensSmartSpawnerItemData.get(stack);
            if (!portable.isEmpty()) spawner.loadPortableData(portable, level.registryAccess());
            if (spawner.ownerId() == null && placer instanceof Player player) spawner.setOwner(player);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.35,
                    pos.getY() + 0.45 + random.nextDouble() * 0.25,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.35, 0, 0.015, 0);
        }
        if (random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5,
                    pos.getY() + 0.9, pos.getZ() + 0.5, 0, 0.02, 0);
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack drop = new ItemStack(NexGensNeoForge.SMART_SPAWNER_ITEM.get());
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (entity instanceof SmartSpawnerBlockEntityCore spawner && spawner.getLevel() != null) {
            NexGensSmartSpawnerItemData.set(drop, spawner.saveCustomOnly(spawner.getLevel().registryAccess()));
        }
        return List.of(drop);
    }
}
