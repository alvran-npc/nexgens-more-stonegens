package dev.nexgens.common.sell;

import java.math.BigDecimal;
import java.util.UUID;

/** Public Sell System API. Mutating and reading methods must run on the logical server thread. */
public interface NexGensSellApi {
    boolean isEnabled();
    long getUnitPrice(String itemId);
    BigDecimal getEffectiveMultiplier(UUID playerId, String dimensionId);
    void setPlayerMultiplier(UUID playerId, BigDecimal multiplier);
    void setDimensionMultiplier(String dimensionId, BigDecimal multiplier);
    void setEventMultiplier(String eventId, BigDecimal multiplier);
    void clearEventMultiplier(String eventId);
}
