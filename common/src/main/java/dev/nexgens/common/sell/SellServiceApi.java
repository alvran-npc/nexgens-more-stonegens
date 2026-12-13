package dev.nexgens.common.sell;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Supplier;

/** Small server-neutral implementation of the public sell API. */
public final class SellServiceApi implements NexGensSellApi {
    private final Supplier<SellSettings> settings;
    private final Supplier<SellPriceTable> prices;
    private final SellMultiplierService multipliers;
    private final Runnable serverThreadCheck;

    public SellServiceApi(Supplier<SellSettings> settings, Supplier<SellPriceTable> prices,
                          SellMultiplierService multipliers, Runnable serverThreadCheck) {
        this.settings = settings;
        this.prices = prices;
        this.multipliers = multipliers;
        this.serverThreadCheck = serverThreadCheck;
    }

    @Override public boolean isEnabled() { serverThreadCheck.run(); return settings.get().enabled(); }
    @Override public long getUnitPrice(String itemId) { serverThreadCheck.run(); return prices.get().unitPrice(itemId); }
    @Override public BigDecimal getEffectiveMultiplier(UUID playerId, String dimensionId) {
        return multipliers.effectiveMultiplier(playerId, dimensionId, settings.get().multiplierCap());
    }
    @Override public void setPlayerMultiplier(UUID playerId, BigDecimal multiplier) {
        multipliers.setPlayerMultiplier(playerId, multiplier);
    }
    @Override public void setDimensionMultiplier(String dimensionId, BigDecimal multiplier) {
        multipliers.setDimensionMultiplier(dimensionId, multiplier);
    }
    @Override public void setEventMultiplier(String eventId, BigDecimal multiplier) {
        multipliers.setEventMultiplier(eventId, multiplier);
    }
    @Override public void clearEventMultiplier(String eventId) { multipliers.clearEventMultiplier(eventId); }
}
