package dev.nexgens.neoforge;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.nexgens.common.economy.EconomyConfigLoader;
import dev.nexgens.common.economy.EconomySettings;
import dev.nexgens.common.economy.NexGensEconomy;
import dev.nexgens.common.economy.NexGensEconomyApi;
import dev.nexgens.common.sell.NexGensSell;
import dev.nexgens.common.sell.SellConfigLoader;
import dev.nexgens.common.sell.SellEngine;
import dev.nexgens.common.sell.SellMultiplierService;
import dev.nexgens.common.sell.SellPriceTable;
import dev.nexgens.common.sell.SellQuote;
import dev.nexgens.common.sell.SellServiceApi;
import dev.nexgens.common.sell.SellSettings;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/** NeoForge command and inventory adapter for the shared Sell System. */
public final class NeoForgeSell {
    private static final Logger LOGGER = Logger.getLogger("NexGens");
    private static volatile MinecraftServer server;
    private static volatile SellSettings settings = SellSettings.defaults();
    private static volatile SellPriceTable prices = new SellPriceTable(Map.of());
    private static volatile SellMultiplierService multipliers;
    private static volatile dev.nexgens.common.sell.NexGensSellApi publicApi;

    private NeoForgeSell() { }

    public static void bindServer(MinecraftServer currentServer) { server = currentServer; }

    public static void stop() {
        NexGensSell.unbind(publicApi);
        publicApi = null;
        multipliers = null;
        server = null;
    }

    public static void reload(Path configDirectory, Logger logger) {
        EconomySettings moneySettings = EconomyConfigLoader.load(configDirectory, logger::warning);
        Runnable threadCheck = () -> {
            MinecraftServer active = server;
            if (active != null && !active.isSameThread()) {
                throw new IllegalStateException("NexGens Sell API must be called on the server thread.");
            }
        };
        var loaded = SellConfigLoader.load(configDirectory, moneySettings, threadCheck, logger::warning);
        SellPriceTable validPrices = loaded.prices().retaining(itemId -> {
            ResourceLocation id = ResourceLocation.tryParse(itemId);
            boolean known = id != null && BuiltInRegistries.ITEM.getOptional(id).isPresent();
            if (!known) logger.warning("Skipping unknown sell item ID '" + itemId
                    + "'. Check config/nexgens/sell-prices.properties.");
            return known;
        });

        Map<String, BigDecimal> activeEvents = multipliers == null
                ? Map.of() : multipliers.activeEventMultipliers();
        settings = loaded.settings();
        prices = validPrices;
        multipliers = loaded.multipliers();
        activeEvents.forEach(multipliers::setEventMultiplier);

        NexGensSell.unbind(publicApi);
        publicApi = new SellServiceApi(() -> settings, () -> prices, multipliers, threadCheck);
        NexGensSell.bind(publicApi);
        logger.info("NexGens Sell System loaded. Enabled: " + settings.enabled()
                + ", priced items: " + prices.entries().size() + ".");
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sell")
                .then(Commands.literal("hand").executes(context -> sellHand(context.getSource().getPlayerOrException())))
                .then(Commands.literal("all").executes(context -> sellAll(context.getSource().getPlayerOrException()))));
        dispatcher.register(Commands.literal("worth")
                .executes(context -> worth(context.getSource().getPlayerOrException())));
    }

    private static int sellHand(ServerPlayer player) throws CommandSyntaxException {
        requireSell();
        NexGensEconomyApi economy = requireEconomy();
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) return fail(player, "Hold an item to sell.");
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        int count = stack.getCount();
        Map<String, Integer> counts = Map.of(itemId, count);
        Optional<SellQuote> result = quote(player, counts);
        if (result.isEmpty()) return fail(player, "This item has no sell value or its total is below the minimum currency unit.");
        SellQuote quote = result.get();
        ListTag after = snapshotAfter(player.getInventory(), () ->
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        if (after == null || !commitSale(player, economy, quote, after)) {
            return fail(player, "The sale could not be completed. Any pending sale will be recovered when you reconnect.");
        }
        sendSaleFeedback(player, economy, quote);
        return 1;
    }

    private static int sellAll(ServerPlayer player) throws CommandSyntaxException {
        requireSell();
        NexGensEconomyApi economy = requireEconomy();
        Inventory inventory = player.getInventory();
        List<SlotSale> plan = new ArrayList<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        // Main inventory and hotbar only. Equipped armor and offhand items are not sold.
        for (int slot = 0; slot < Math.min(36, inventory.getContainerSize()); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (prices.unitPrice(itemId) <= 0) continue;
            counts.merge(itemId, stack.getCount(), Math::addExact);
            plan.add(new SlotSale(slot, stack.getCount()));
        }
        Optional<SellQuote> result = quote(player, counts);
        if (result.isEmpty()) return fail(player, "You have no sellable items in your inventory.");
        SellQuote quote = result.get();
        ListTag after = snapshotAfter(inventory, () -> {
            for (SlotSale sale : plan) {
                ItemStack current = inventory.getItem(sale.slot());
                if (current.isEmpty()) continue;
                if (current.getCount() <= sale.count()) inventory.setItem(sale.slot(), ItemStack.EMPTY);
                else current.shrink(sale.count());
            }
        });
        if (after == null || !commitSale(player, economy, quote, after)) {
            return fail(player, "The sale could not be completed. Any pending sale will be recovered when you reconnect.");
        }
        sendSaleFeedback(player, economy, quote);
        return 1;
    }

    /** Builds a post-sale snapshot without leaving the player's live inventory changed. */
    private static ListTag snapshotAfter(Inventory inventory, Runnable mutation) {
        ListTag before = inventory.save(new ListTag());
        try {
            mutation.run();
            inventory.setChanged();
            return inventory.save(new ListTag());
        } catch (RuntimeException exception) {
            LOGGER.warning("Could not prepare a sale inventory snapshot: " + exception.getMessage());
            return null;
        } finally {
            inventory.clearContent();
            inventory.load(before);
            inventory.setChanged();
        }
    }

    /**
     * Journals the sale, applies and saves the inventory change, then credits the balance
     * and removes the journal in one world-data save. A crash at any intermediate point
     * is recovered by onPlayerJoin without paying twice or restoring sold items.
     */
    private static boolean commitSale(ServerPlayer player, NexGensEconomyApi economy,
                                      SellQuote quote, ListTag inventoryAfter) {
        MinecraftServer activeServer = player.getServer();
        if (activeServer == null) return false;
        EconomySavedData data = EconomySavedData.get(activeServer);
        if (data.hasPendingSale(activeServer, player.getUUID())) return false;

        long balanceBefore = economy.getBalance(player.getUUID());
        if (!data.beginSale(activeServer, player.getUUID(), quote.totalMinorUnits(), balanceBefore, inventoryAfter)) {
            return false;
        }

        try {
            Inventory inventory = player.getInventory();
            inventory.clearContent();
            inventory.load(inventoryAfter.copy());
            inventory.setChanged();
            player.containerMenu.broadcastChanges();
            activeServer.getPlayerList().saveAll();

            if (!data.completeSale(activeServer, player.getUUID())) {
                player.connection.disconnect(Component.literal(
                        "Your sale is saved and will be recovered after reconnecting."));
                return false;
            }
            return true;
        } catch (RuntimeException exception) {
            LOGGER.warning("Sale journal retained for recovery of " + player.getGameProfile().getName()
                    + ": " + exception.getMessage());
            player.connection.disconnect(Component.literal(
                    "Your sale is being recovered. Please reconnect in a moment."));
            return false;
        }
    }

    /** Recovers a journaled sale before the player can continue playing. */
    public static void onPlayerJoin(ServerPlayer player) {
        MinecraftServer activeServer = player.getServer();
        if (activeServer == null) return;
        EconomySavedData data = EconomySavedData.get(activeServer);
        ListTag inventoryAfter = data.pendingInventory(activeServer, player.getUUID());
        if (inventoryAfter == null) return;
        try {
            Inventory inventory = player.getInventory();
            inventory.clearContent();
            inventory.load(inventoryAfter);
            inventory.setChanged();
            player.containerMenu.broadcastChanges();
            activeServer.getPlayerList().saveAll();
            if (!data.completeSale(activeServer, player.getUUID())) {
                LOGGER.warning("Could not complete recovered sale for " + player.getGameProfile().getName()
                        + "; the pending journal has been retained.");
                player.connection.disconnect(Component.literal(
                        "Your pending sale could not be paid yet. Please contact an administrator."));
                return;
            }
            player.sendSystemMessage(Component.literal(
                    "A pending sale was recovered and its payment has been added to your balance."));
        } catch (RuntimeException exception) {
            LOGGER.warning("Could not recover pending sale for " + player.getGameProfile().getName()
                    + ": " + exception.getMessage());
            player.connection.disconnect(Component.literal(
                    "Your pending sale is still being recovered. Please reconnect later."));
        }
    }

    private static int worth(ServerPlayer player) throws CommandSyntaxException {
        requireSell();
        NexGensEconomyApi economy = requireEconomy();
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) return fail(player, "Hold an item to check its sell value.");
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        long unitPrice = prices.unitPrice(itemId);
        if (unitPrice <= 0) return fail(player, "This item does not have a sell price.");
        BigDecimal multiplier = multipliers.effectiveMultiplier(player.getUUID(),
                player.serverLevel().dimension().location().toString(), settings.multiplierCap());
        Optional<SellQuote> result = quote(player, Map.of(itemId, stack.getCount()));
        if (result.isEmpty()) return fail(player, "This stack currently has no payable sell value.");
        SellQuote quote = result.get();
        player.sendSystemMessage(Component.literal("Sell value: " + economy.format(unitPrice)
                + " each. Stack value: " + economy.format(quote.totalMinorUnits())
                + " for " + stack.getCount() + " item(s). Multiplier: " + multiplier.toPlainString() + "x."));
        return 1;
    }

    private static Optional<SellQuote> quote(ServerPlayer player, Map<String, Integer> counts) {
        return SellEngine.quote(counts, player.getUUID(), player.serverLevel().dimension().location().toString(),
                prices, settings, multipliers);
    }

    private static void sendSaleFeedback(ServerPlayer player, NexGensEconomyApi economy, SellQuote quote) {
        String amount = economy.format(quote.totalMinorUnits());
        String message = "Sold " + quote.totalItems() + " item(s) for " + amount + ".";
        if (settings.chatFeedback()) player.sendSystemMessage(Component.literal(message));
        if (settings.actionBarFeedback()) player.displayClientMessage(Component.literal(message), true);
        if (settings.titleFeedback()) {
            player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Items sold")));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("You earned " + amount)));
        }
        if (settings.soundFeedback()) {
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.75F, 1.15F);
        }
    }

    private static int fail(ServerPlayer player, String message) {
        player.displayClientMessage(Component.literal(message), true);
        return 0;
    }

    private static void requireSell() throws CommandSyntaxException {
        if (!settings.enabled() || multipliers == null) {
            throw new SimpleCommandExceptionType(Component.literal("NexGens Sell System is disabled.")).create();
        }
    }

    private static NexGensEconomyApi requireEconomy() throws CommandSyntaxException {
        NexGensEconomyApi economy = NexGensEconomy.get().orElse(null);
        if (economy == null || !economy.isEnabled()) {
            throw new SimpleCommandExceptionType(Component.literal("NexGens Economy is disabled or unavailable.")).create();
        }
        return economy;
    }

    private record SlotSale(int slot, int count) { }
}
