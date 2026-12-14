package dev.nexgens.fabric;

import com.mojang.brigadier.CommandDispatcher;
import dev.nexgens.common.AutoGeneratorConfigLoader;
import dev.nexgens.common.AutoGeneratorSettings;
import dev.nexgens.common.AutoGeneratorType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import dev.nexgens.fabric.recipe.NetheriteAutoGeneratorRecipe;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.List;
import java.util.logging.Logger;

public final class NexGensFabric implements ModInitializer {
    public static final String MOD_ID = "nexgens";
    public static final Logger LOGGER = Logger.getLogger("NexGens");

    public static final AutoGenBlock AUTO_BLOCK = registerBlock(AutoGeneratorType.LEGACY);
    public static final AutoGenBlock STONE_BLOCK = registerBlock(AutoGeneratorType.STONE);
    public static final AutoGenBlock COAL_BLOCK = registerBlock(AutoGeneratorType.COAL);
    public static final AutoGenBlock IRON_BLOCK = registerBlock(AutoGeneratorType.IRON);
    public static final AutoGenBlock COPPER_BLOCK = registerBlock(AutoGeneratorType.COPPER);
    public static final AutoGenBlock GOLD_BLOCK = registerBlock(AutoGeneratorType.GOLD);
    public static final AutoGenBlock DIAMOND_BLOCK = registerBlock(AutoGeneratorType.DIAMOND);
    public static final AutoGenBlock EMERALD_BLOCK = registerBlock(AutoGeneratorType.EMERALD);
    public static final AutoGenBlock LAPIS_BLOCK = registerBlock(AutoGeneratorType.LAPIS);
    public static final AutoGenBlock AMETHYST_BLOCK = registerBlock(AutoGeneratorType.AMETHYST);
    public static final AutoGenBlock NETHERITE_BLOCK = registerBlock(AutoGeneratorType.NETHERITE);

    public static final Item AUTO_ITEM = registerItem(AutoGeneratorType.LEGACY, AUTO_BLOCK);
    public static final Item STONE_ITEM = registerItem(AutoGeneratorType.STONE, STONE_BLOCK);
    public static final Item COAL_ITEM = registerItem(AutoGeneratorType.COAL, COAL_BLOCK);
    public static final Item IRON_ITEM = registerItem(AutoGeneratorType.IRON, IRON_BLOCK);
    public static final Item COPPER_ITEM = registerItem(AutoGeneratorType.COPPER, COPPER_BLOCK);
    public static final Item GOLD_ITEM = registerItem(AutoGeneratorType.GOLD, GOLD_BLOCK);
    public static final Item DIAMOND_ITEM = registerItem(AutoGeneratorType.DIAMOND, DIAMOND_BLOCK);
    public static final Item EMERALD_ITEM = registerItem(AutoGeneratorType.EMERALD, EMERALD_BLOCK);
    public static final Item LAPIS_ITEM = registerItem(AutoGeneratorType.LAPIS, LAPIS_BLOCK);
    public static final Item AMETHYST_ITEM = registerItem(AutoGeneratorType.AMETHYST, AMETHYST_BLOCK);
    public static final Item NETHERITE_ITEM = registerItem(AutoGeneratorType.NETHERITE, NETHERITE_BLOCK);

    public static final List<AutoGenBlock> ALL_BLOCKS = List.of(AUTO_BLOCK, STONE_BLOCK, COAL_BLOCK, IRON_BLOCK,
            COPPER_BLOCK, GOLD_BLOCK, DIAMOND_BLOCK, EMERALD_BLOCK, LAPIS_BLOCK, AMETHYST_BLOCK, NETHERITE_BLOCK);
    public static final List<Item> GENERATOR_ITEMS = List.of(STONE_ITEM, COAL_ITEM, IRON_ITEM, COPPER_ITEM, GOLD_ITEM,
            DIAMOND_ITEM, EMERALD_ITEM, LAPIS_ITEM, AMETHYST_ITEM, NETHERITE_ITEM);

    public static final RecipeSerializer<NetheriteAutoGeneratorRecipe> NETHERITE_RECIPE_SERIALIZER = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER, NexGensIds.fromNamespaceAndPath(MOD_ID, "netherite_auto_generator"), NetheriteAutoGeneratorRecipe.SERIALIZER);

    public static final BlockEntityType<AutoGenBlockEntity> AUTO_BE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, NexGensIds.fromNamespaceAndPath(MOD_ID, "auto_generator"),
            FabricBlockEntityTypeBuilder.create(AutoGenBlockEntity::new,
                    ALL_BLOCKS.toArray(net.minecraft.world.level.block.Block[]::new)).build());

    public static final CreativeModeTab CREATIVE_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB, NexGensIds.fromNamespaceAndPath(MOD_ID, "nexgens"),
            FabricItemGroup.builder().title(Component.translatable("itemGroup.nexgens"))
                    .icon(() -> new ItemStack(STONE_ITEM))
                    .displayItems((parameters, output) -> GENERATOR_ITEMS.forEach(output::accept)).build());

    public static volatile AutoGeneratorSettings AUTO_SETTINGS = AutoGeneratorSettings.defaults();

    private static BlockBehaviour.Properties blockProperties() {
        return BlockBehaviour.Properties.of().strength(50.0F, 1200.0F)
                .sound(SoundType.METAL).pushReaction(PushReaction.BLOCK).noOcclusion();
    }

    private static AutoGenBlock registerBlock(AutoGeneratorType type) {
        return Registry.register(BuiltInRegistries.BLOCK, NexGensIds.fromNamespaceAndPath(MOD_ID, type.registryId()), new AutoGenBlock(blockProperties(), type));
    }

    private static Item registerItem(AutoGeneratorType type, AutoGenBlock block) {
        return Registry.register(BuiltInRegistries.ITEM, NexGensIds.fromNamespaceAndPath(MOD_ID, type.registryId()),
                new AutoGenBlockItem(block, AutoGenBlockItem.createProperties(type)));
    }

    public static Item itemFor(AutoGenBlock block) {
        return switch (block.generatorType()) {
            case LEGACY -> AUTO_ITEM;
            case STONE -> STONE_ITEM;
            case COAL -> COAL_ITEM;
            case IRON -> IRON_ITEM;
            case COPPER -> COPPER_ITEM;
            case GOLD -> GOLD_ITEM;
            case DIAMOND -> DIAMOND_ITEM;
            case EMERALD -> EMERALD_ITEM;
            case LAPIS -> LAPIS_ITEM;
            case AMETHYST -> AMETHYST_ITEM;
            case NETHERITE -> NETHERITE_ITEM;
        };
    }

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> reloadAll());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!(state.getBlock() instanceof AutoGenBlock)) return true;
            if (!(blockEntity instanceof AutoGenBlockEntity generator)) return false;
            boolean operator = player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                    && serverPlayer.hasPermissions(2);
            boolean privileged = player.isCreative() || operator;
            if (!privileged && !generator.canAccess(player)) {
                player.displayClientMessage(Component.literal("You cannot break this generator."), true);
                return false;
            }
            if (!privileged && !player.getMainHandItem().is(Items.DIAMOND_PICKAXE)) {
                player.displayClientMessage(Component.literal("Requires a Diamond Pickaxe."), true);
                return false;
            }
            return true;
        });
        LOGGER.info("NexGens 0.0.2-BETA initialized.");
    }

    public static void reloadAll() {
        var configDirectory = FabricLoader.getInstance().getConfigDir();
        GeneratorHooks.reload(configDirectory);
        AUTO_SETTINGS = AutoGeneratorConfigLoader.load(configDirectory, LOGGER::warning);
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nexgens").requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload").executes(context -> {
                    reloadAll();
                    context.getSource().sendSuccess(() -> Component.literal("NexGens configuration reloaded."), true);
                    return 1;
                })));
    }
}
