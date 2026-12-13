package dev.nexgens.common.sell;

import java.util.Optional;

/** Entry point for mods integrating with NexGens sell prices and multiplier events. */
public final class NexGensSell {
    private static volatile NexGensSellApi api;
    private NexGensSell() { }

    public static Optional<NexGensSellApi> get() { return Optional.ofNullable(api); }
    public static void bind(NexGensSellApi provider) { api = provider; }
    public static void unbind(NexGensSellApi provider) { if (api == provider) api = null; }
}
