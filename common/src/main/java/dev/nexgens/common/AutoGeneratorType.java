package dev.nexgens.common;

import java.util.List;
import java.util.random.RandomGenerator;

/** Fixed-purpose portable generator types introduced in NexGens 0.0.2-BETA. */
public enum AutoGeneratorType {
    // The legacy all-purpose generator continues to use the server's auto-generator.properties interval.
    LEGACY("auto_cobble_nether_gens", "Auto Cobble Nether Gens", "minecraft:stone", 0, List.of()),

    // Production intervals are in server ticks (20 ticks = 1 second). Rarer resources take longer.
    STONE("stone_auto_generator", "Stone Auto Generator", "minecraft:stone", 20, List.of(
            drop("minecraft:stone"), drop("minecraft:cobblestone"), drop("minecraft:granite"),
            drop("minecraft:andesite"), drop("minecraft:diorite"), drop("minecraft:cobbled_deepslate"),
            drop("minecraft:deepslate"))),
    COAL("coal_auto_generator", "Coal Auto Generator", "minecraft:coal_block", 40, List.of(
            drop("minecraft:coal"))),
    COPPER("copper_auto_generator", "Copper Auto Generator", "minecraft:copper_block", 60, List.of(
            drop("minecraft:raw_copper"))),
    IRON("iron_auto_generator", "Iron Auto Generator", "minecraft:iron_block", 80, List.of(
            drop("minecraft:raw_iron"), drop("minecraft:iron_nugget"))),
    LAPIS("lapis_auto_generator", "Lapis Auto Generator", "minecraft:lapis_block", 120, List.of(
            drop("minecraft:lapis_lazuli"))),
    GOLD("gold_auto_generator", "Gold Auto Generator", "minecraft:gold_block", 160, List.of(
            drop("minecraft:raw_gold"), drop("minecraft:gold_nugget"))),
    AMETHYST("amethyst_auto_generator", "Amethyst Auto Generator", "minecraft:amethyst_block", 200, List.of(
            drop("minecraft:amethyst_shard"))),
    DIAMOND("diamond_auto_generator", "Diamond Auto Generator", "minecraft:diamond_block", 300, List.of(
            drop("minecraft:diamond"))),
    EMERALD("emerald_auto_generator", "Emerald Auto Generator", "minecraft:emerald_block", 400, List.of(
            drop("minecraft:emerald"))),
    NETHERITE("netherite_auto_generator", "Netherite Auto Generator", "minecraft:netherite_block", 1200, List.of(
            drop("minecraft:ancient_debris"), drop("minecraft:netherite_scrap")));

    private final String registryId;
    private final String displayName;
    private final String coreBlockId;
    private final int productionIntervalTicks;
    private final List<GeneratorDrop> drops;
    private final double totalWeight;

    AutoGeneratorType(String registryId, String displayName, String coreBlockId,
                      int productionIntervalTicks, List<GeneratorDrop> drops) {
        if (productionIntervalTicks < 0) throw new IllegalArgumentException("productionIntervalTicks cannot be negative");
        this.registryId = registryId;
        this.displayName = displayName;
        this.coreBlockId = coreBlockId;
        this.productionIntervalTicks = productionIntervalTicks;
        this.drops = List.copyOf(drops);
        this.totalWeight = this.drops.stream().mapToDouble(GeneratorDrop::weight).sum();
    }

    public String registryId() { return registryId; }
    public String displayName() { return displayName; }
    public String coreBlockId() { return coreBlockId; }
    public int productionIntervalTicks() { return productionIntervalTicks; }
    public double productionIntervalSeconds() { return productionIntervalTicks / 20.0D; }
    public List<GeneratorDrop> drops() { return drops; }
    public boolean isSpecialized() { return this != LEGACY; }

    public GeneratorDrop chooseDrop(RandomGenerator random) {
        if (drops.isEmpty()) return null;
        double cursor = random.nextDouble() * totalWeight;
        GeneratorDrop last = drops.get(drops.size() - 1);
        for (GeneratorDrop drop : drops) {
            cursor -= drop.weight();
            if (cursor < 0.0D) return drop;
        }
        return last;
    }

    private static GeneratorDrop drop(String itemId) { return drop(itemId, 1.0D); }
    private static GeneratorDrop drop(String itemId, double weight) { return new GeneratorDrop(itemId, 1, weight); }
}
