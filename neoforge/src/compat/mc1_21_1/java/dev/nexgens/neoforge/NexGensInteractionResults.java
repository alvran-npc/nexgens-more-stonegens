package dev.nexgens.neoforge;

import net.minecraft.world.InteractionResult;

/** Minecraft 1.21.1 interaction result compatibility adapter. */
final class NexGensInteractionResults {
    private NexGensInteractionResults() { }

    static InteractionResult sidedSuccess(boolean clientSide) {
        return InteractionResult.sidedSuccess(clientSide);
    }
}
