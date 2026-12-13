# NexGens Sell System

## Player commands

- `/sell hand` sells the entire stack in the main hand.
- `/sell all` sells priced items in the 36 main inventory and hotbar slots. Armor and offhand are not sold.
- `/worth` displays the configured unit price, current stack value, and effective multiplier for the item in the main hand.

## Configuration files

- `config/nexgens/sell.properties`: module enable flag, multiplier cap and feedback channels.
- `config/nexgens/sell-prices.properties`: item registry IDs and unit prices. Supports vanilla and modded IDs.
- `config/nexgens/sell-player-multipliers.properties`: persistent UUID multiplier overrides.
- `config/nexgens/sell-dimension-multipliers.properties`: persistent dimension multiplier overrides. Use full IDs such as `minecraft:the_nether`.

The effective multiplier is calculated as:

`min(multiplier-cap, player multiplier × dimension multiplier × each active event multiplier)`

Default multiplier is 1.0 for each source. Active event multipliers are managed by the public Sell API and are transient until the Timed Events feature is implemented.

## Feedback

`feedback.chat`, `feedback.action-bar`, `feedback.title`, and `feedback.sound` independently control successful sale feedback.

## Safety notes

Commands execute on the server thread. `/sell all` only scans the 36 main inventory and hotbar slots; armor and offhand items are left untouched. Unpriced items are not removed. A sale is rejected when the price table has no priced items, the calculated payout is below one minor currency unit, or the payout overflows a signed 64-bit amount.

Sales use a world-saved pending transaction journal. The post-sale inventory snapshot is written before the live inventory changes. The updated player inventory is then saved before the payout is credited and the journal is removed. If the server stops unexpectedly during those steps, the pending snapshot is reapplied and credited when that player next joins. This recovery path is implemented in both loader adapters, but abrupt-process crash recovery still requires dedicated runtime testing before it can be considered verified. The current implementation forces a player-data save before clearing the transaction journal; that call saves all currently online players, prioritizing durability over the cost of a manual sell command.
