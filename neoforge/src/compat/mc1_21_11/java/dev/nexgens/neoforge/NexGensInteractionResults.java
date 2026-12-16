package dev.nexgens.neoforge;

import net.minecraft.world.InteractionResult;

/** Minecraft 1.21.11 interaction result compatibility adapter. */
final class NexGensInteractionResults {
    private NexGensInteractionResults() { }

    /** Mirrors the old sidedSuccess behavior: consume on the client, swing on the server. */
    static InteractionResult sidedSuccess(boolean clientSide) {
        return clientSide ? InteractionResult.CONSUME : InteractionResult.SUCCESS_SERVER;
    }
}
