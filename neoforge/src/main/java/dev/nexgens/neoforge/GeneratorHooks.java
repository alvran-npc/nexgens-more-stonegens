package dev.nexgens.neoforge;

import dev.nexgens.common.GeneratorConfigLoader;
import dev.nexgens.common.GeneratorDecisionEngine;
import dev.nexgens.common.GeneratorKind;
import dev.nexgens.common.GeneratorSettings;
import dev.nexgens.common.OreEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/** NeoForge-side adapter. All world access is performed on the server thread. */
public final class GeneratorHooks {
    private static final Logger LOGGER = Logger.getLogger("NexGens");
    private static volatile GeneratorSettings settings = GeneratorSettings.defaults();

    private GeneratorHooks() { }

    public static void reload(Path configDirectory) {
        GeneratorSettings loaded = GeneratorConfigLoader.load(configDirectory, LOGGER::warning);
        List<OreEntry> validOverworld = validateTable(loaded.overworldOres());
        List<OreEntry> validNether = validateTable(loaded.netherOres());
        settings = new GeneratorSettings(
                loaded.overworldEnabled(), loaded.netherEnabled(), loaded.playerSearchRadius(),
                loaded.useDeepslateVariants(), loaded.overworldChance(), loaded.netherChance(),
                validOverworld, validNether
        );
        LOGGER.info("NexGens generator settings loaded. Overworld entries: " + validOverworld.size()
                + ", Nether entries: " + validNether.size() + ".");
    }

    private static List<OreEntry> validateTable(List<OreEntry> configured) {
        List<OreEntry> valid = new ArrayList<>(configured.size());
        for (OreEntry entry : configured) {
            ResourceLocation id = ResourceLocation.tryParse(entry.blockId());
            if (id == null || BuiltInRegistries.BLOCK.getOptional(id).isEmpty()) {
                LOGGER.warning("Skipping unknown ore block ID '" + entry.blockId()
                        + "'. Check config/nexgens/generator.properties.");
                continue;
            }
            valid.add(entry);
        }
        return List.copyOf(valid);
    }

    public static GeneratorSettings currentSettings() {
        return settings;
    }

    /**
     * Finds the nearest online player without filtering by game mode.
     * Spectators and creative players are intentionally eligible; Hardcore worlds
     * use Survival players and are therefore included as well.
     */
    public static ServerPlayer nearestPlayerIncludingAllGameModes(ServerLevel level, BlockPos pos, double radius) {
        double centerX = pos.getX() + 0.5D;
        double centerY = pos.getY() + 0.5D;
        double centerZ = pos.getZ() + 0.5D;
        double radiusSquared = radius * radius;
        double nearestDistanceSquared = radiusSquared;
        ServerPlayer nearest = null;
        for (ServerPlayer candidate : level.players()) {
            double distanceSquared = candidate.distanceToSqr(centerX, centerY, centerZ);
            if (distanceSquared <= nearestDistanceSquared) {
                nearestDistanceSquared = distanceSquared;
                nearest = candidate;
            }
        }
        return nearest;
    }

    public static BlockState transform(Level level, BlockPos pos, BlockState originalState, BlockState proposedState) {
        if (!(level instanceof ServerLevel serverLevel) || level.isClientSide) return proposedState;

        GeneratorKind kind;
        if (proposedState.is(Blocks.COBBLESTONE) || proposedState.is(Blocks.STONE)) {
            if (!level.dimension().equals(Level.OVERWORLD)) return proposedState;
            kind = GeneratorKind.OVERWORLD;
        } else if (proposedState.is(Blocks.BASALT)) {
            if (!level.dimension().equals(Level.NETHER)) return proposedState;
            kind = GeneratorKind.NETHER;
        } else {
            return proposedState;
        }

        ServerPlayer nearest = nearestPlayerIncludingAllGameModes(serverLevel, pos, settings.playerSearchRadius());
        if (nearest == null) return proposedState;

        Optional<OreEntry> selected = GeneratorDecisionEngine.chooseOre(
                kind, nearest.experienceLevel, settings,
                level.random.nextDouble(), level.random.nextDouble()
        );
        if (selected.isEmpty()) return proposedState;

        ResourceLocation oreId = ResourceLocation.tryParse(selected.get().blockId());
        if (oreId == null) return proposedState;
        if (kind == GeneratorKind.OVERWORLD && settings.useDeepslateVariants() && pos.getY() < 0) {
            ResourceLocation deepId = ResourceLocation.fromNamespaceAndPath(
                    oreId.getNamespace(), "deepslate_" + oreId.getPath()
            );
            if (BuiltInRegistries.BLOCK.getOptional(deepId).isPresent()) oreId = deepId;
        }
        return BuiltInRegistries.BLOCK.getOptional(oreId)
                .map(block -> block.defaultBlockState())
                .orElse(proposedState);
    }
}
