# NexGens Economy API

NexGens exposes its economy service from the common module through `dev.nexgens.common.economy.NexGensEconomy`.

## Access the API

```java
import dev.nexgens.common.economy.NexGensEconomy;
import dev.nexgens.common.economy.NexGensEconomyApi;

NexGensEconomy.get().ifPresent(api -> {
    long balance = api.getBalance(player.getUUID());
    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(api.format(balance)));
});
```

## Modify balances

```java
NexGensEconomy.get().ifPresent(api -> {
    // All amounts are integer minor units. With two decimal places, 1250 means 12.50.
    api.deposit(player.getUUID(), 1250L);
    api.withdraw(player.getUUID(), 250L);
    api.setBalance(player.getUUID(), 5000L);
});
```

## API contract

- Call every API method on the logical server thread. Off-thread calls throw `IllegalStateException` rather than touching world data unsafely.
- Amounts use integer minor units, not floating-point values. The configured `decimal-places` setting determines the scale.
- The service is available after the world server starts and is unbound during server shutdown.
- Player balances are stored in the world's overworld saved data and remain available while players are offline.
- `deposit`, `withdraw`, `setBalance`, and `transfer` return `false` for invalid amounts, insufficient funds, overflow, or a disabled economy module.
- A player's first account receives `starting-balance` when they first join while the economy module is enabled.
