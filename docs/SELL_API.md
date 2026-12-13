# NexGens Sell API

The Sell API is available from the common module through `NexGensSell.get()` while a world is running.

All methods that read sell configuration or modify multipliers must be called on the logical server thread. Mod integrations should tolerate the API being absent when NexGens is not loaded or no world is active.

```java
NexGensSell.get().ifPresent(sell -> {
    long rawIronUnitPrice = sell.getUnitPrice("minecraft:raw_iron");
    BigDecimal currentMultiplier = sell.getEffectiveMultiplier(
        player.getUUID(), player.serverLevel().dimension().location().toString()
    );
});
```

## Multiplier integration

The API supports persistent per-player and per-dimension multiplier overrides, plus transient event multipliers. Event multipliers are intended for the Timed Events module and are cleared when the server stops.

```java
NexGensSell.get().ifPresent(sell -> {
    sell.setPlayerMultiplier(player.getUUID(), new BigDecimal("1.25"));
    sell.setDimensionMultiplier("minecraft:the_nether", new BigDecimal("1.5"));
    sell.setEventMultiplier("weekend_sale", new BigDecimal("2.0"));
});
```

Remove an event multiplier when its event ends:

```java
NexGensSell.get().ifPresent(sell -> sell.clearEventMultiplier("weekend_sale"));
```

Multipliers are combined multiplicatively and capped by `multiplier-cap` in `sell.properties`.

## Price configuration

Item values are integer minor units internally. `sell-prices.properties` uses a decimal point in price values, regardless of the currency display separators in `economy.properties`.

```properties
minecraft:raw_iron=0.50
examplemod:charged_crystal=12.75
```

Unknown item IDs are ignored with a warning. Only configured items can be sold.
