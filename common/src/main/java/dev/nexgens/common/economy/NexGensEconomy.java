package dev.nexgens.common.economy;

import java.util.Optional;

/** Entry point for other mods to discover the active NexGens economy service. */
public final class NexGensEconomy {
    private static volatile NexGensEconomyApi api;

    private NexGensEconomy() { }

    public static Optional<NexGensEconomyApi> get() {
        return Optional.ofNullable(api);
    }

    /** Used by a loader when its world-backed economy service becomes available. */
    public static void bind(NexGensEconomyApi provider) {
        api = provider;
    }

    /** Clears only the provider that is being shut down. */
    public static void unbind(NexGensEconomyApi provider) {
        if (api == provider) api = null;
    }
}
