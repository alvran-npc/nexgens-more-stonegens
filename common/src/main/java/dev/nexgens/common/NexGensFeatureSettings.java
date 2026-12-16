package dev.nexgens.common;

/** Validated player-facing settings for the 0.0.3 world-interaction features. */
public record NexGensFeatureSettings(
        boolean silkTouchSpawners,
        boolean silkTouchSpawnerExperience,
        boolean anvilRestoreEnabled,
        String anvilRepairItem,
        int anvilItemsConsumedPerStage
) {
    public NexGensFeatureSettings {
        if (anvilRepairItem == null || anvilRepairItem.isBlank()) {
            throw new IllegalArgumentException("anvilRepairItem cannot be blank");
        }
        if (anvilItemsConsumedPerStage < 1 || anvilItemsConsumedPerStage > 64) {
            throw new IllegalArgumentException("anvilItemsConsumedPerStage must be between 1 and 64");
        }
    }

    public static NexGensFeatureSettings defaults() {
        return new NexGensFeatureSettings(true, false, true, "minecraft:iron_block", 1);
    }
}
