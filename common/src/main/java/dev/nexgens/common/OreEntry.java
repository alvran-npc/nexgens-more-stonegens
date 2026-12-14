package dev.nexgens.common;

import java.util.Objects;

/** One configurable weighted ore entry. */
public record OreEntry(String blockId, int minLevel, double weight) {
    public OreEntry {
        blockId = Objects.requireNonNull(blockId, "blockId").trim();
        if (blockId.isEmpty()) {
            throw new IllegalArgumentException("blockId cannot be blank");
        }
        if (minLevel < 0) {
            throw new IllegalArgumentException("minLevel cannot be negative");
        }
        if (!Double.isFinite(weight) || weight <= 0.0D) {
            throw new IllegalArgumentException("weight must be finite and greater than zero");
        }
    }

    public boolean isAncientDebris() {
        return blockId.equals("minecraft:ancient_debris") || blockId.equals("ancient_debris");
    }
}
