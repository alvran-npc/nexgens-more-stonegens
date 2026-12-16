package dev.nexgens.common;

/** One possible resource produced by a specialized Auto Generator. */
public record GeneratorDrop(String itemId, int count, double weight) {
    public GeneratorDrop {
        if (itemId == null || itemId.isBlank()) throw new IllegalArgumentException("itemId cannot be blank");
        if (count < 1 || count > 64) throw new IllegalArgumentException("count must be between 1 and 64");
        if (!Double.isFinite(weight) || weight <= 0.0D) throw new IllegalArgumentException("weight must be positive and finite");
    }
}
