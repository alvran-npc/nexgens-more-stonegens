package dev.nexgens.neoforge.mixin;

import dev.nexgens.neoforge.NexGensNeoForge;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Consumes the extra 3+3 Netherite Blocks and one extra Diamond Auto Generator after vanilla's one-per-slot cost. */
@Mixin(value = ResultSlot.class, remap = false)
public abstract class CraftingResultSlotMixin {
    @Shadow(remap = false) @Final private CraftingContainer craftSlots;

    @Inject(method = "onTake", at = @At("TAIL"), remap = false)
    private void nexgens$consumeCountedNetheriteIngredients(Player player, ItemStack crafted, CallbackInfo ci) {
        if (!crafted.is(NexGensNeoForge.NETHERITE_ITEM.get()) || craftSlots.getContainerSize() != 9) return;
        consumeExtra(3, Items.NETHERITE_BLOCK, 3);
        consumeExtra(5, Items.NETHERITE_BLOCK, 3);
        consumeExtra(4, NexGensNeoForge.DIAMOND_ITEM.get(), 1);
    }

    private void consumeExtra(int slot, net.minecraft.world.item.Item expected, int amount) {
        ItemStack stack = craftSlots.getItem(slot);
        // ResultSlot has already consumed the normal one item from this slot.
        // Use Container#removeItem rather than mutating ItemStack directly, so the crafting
        // container is marked changed and the server synchronizes the remaining count.
        if (stack.is(expected) && stack.getCount() >= amount) {
            craftSlots.removeItem(slot, amount);
        }
    }
}
