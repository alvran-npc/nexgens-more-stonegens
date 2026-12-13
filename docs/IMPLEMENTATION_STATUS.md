# NexGens Update Implementation Status

This report separates source implementation from verified build and gameplay status.

## Target
- Mod version: `0.0.1-BETA`
- Minecraft target: `1.21.1`
- Java: `21`
- Loaders: Fabric and NeoForge

## Part A status

The maintainer confirmed that Part A is complete and both loader builds are normal for the prior accepted source. Subsequent visual refinements include the layered 3D block model, natural GUI text, smaller inventory/hand item transforms, and descriptive item lore. The maintainer also confirmed that the prior stone/basalt generator issue was resolved in the accepted revision.

## Part B — Economy Core

| Feature | Source status | Verification |
|---|---|---|
| Shared economy settings and config | Implemented | Common compilation passed |
| Currency symbol, separators, decimal places and starting balance | Implemented | 23 economy smoke assertions passed in the previous milestone |
| Integer minor-unit representation | Implemented | Parsing/formatting checks passed |
| World-persisted online/offline balances | Implemented in both loaders | Maintainer confirmed Economy Core build and normal operation |
| `/balance`, `/pay`, admin give/take/set | Implemented in both loaders | Maintainer confirmed Economy Core build and normal operation |
| Public Economy API | Implemented in common | Source included in both loader JARs by build configuration |

## Part B — Sell System (current milestone)

| Feature | Source status | Verification |
|---|---|---|
| Sell module enable/disable setting | Implemented | Common Java 21 compilation passed |
| Item prices by fully namespaced registry ID | Implemented; supports modded item IDs | Manual smoke check passed for namespaced IDs |
| `/sell hand` | Implemented in Fabric and NeoForge adapters | Loader build pending |
| `/sell all` | Implemented for main inventory and hotbar; armor/offhand are excluded | Loader build pending |
| Crash-safe sale journal | Post-sale inventory snapshot is saved before mutation; inventory is saved before payout and journal clearance; join recovery is wired in both loaders | Source/static review only; abrupt-crash test pending |
| `/worth` | Implemented for the main-hand stack | Loader build pending |
| Player multiplier override | Implemented and stored in config | Manual smoke check passed |
| Dimension multiplier override | Implemented and stored in config | Manual smoke check passed, including IDs containing `:` |
| Active event multipliers | Implemented as transient API-controlled multipliers | Manual smoke check passed; Timed Events integration is future work |
| Multiplicative stacking and configurable cap | Implemented | Manual smoke checks passed, including fractional factors and cap. The first CI JUnit run exposed two test assertion issues; both are corrected in source and await CI rerun. |
| Integer payout calculation and round-down | Implemented | Manual smoke checks passed |
| Chat, action-bar, title and sound feedback toggles | Implemented in both loader adapters | Loader build and in-game checks pending |
| Public Sell API | Implemented in common | Common compilation passed; external-mod integration pending |
| Reload integration | Connected to both loader reload flows | Source/static validation passed; runtime reload pending |
| Unknown item IDs | Skipped with warning during loader registry validation | Static/source check passed; live modded-item registry check pending |

### Sell configuration files

- `config/nexgens/sell.properties`
- `config/nexgens/sell-prices.properties`
- `config/nexgens/sell-player-multipliers.properties`
- `config/nexgens/sell-dimension-multipliers.properties`

See `docs/SELL_SYSTEM.md` and `docs/SELL_API.md` for command and integration details.

## Remaining Part B work

Autosell, Sellwand, Tiered Generators, Generator Shop, Corruption, Timed Events, Generator Management, Player Settings GUI, and remaining Admin Tools have not been implemented yet.

## Build and verification gate

The current source snapshot's shared Java code and standalone smoke test were run with Java 21. The maintainer's first Gradle JUnit run compiled common and test classes but reported 2 failed assertions out of 26 tests. Those failures have been addressed: the payout expectation was corrected from 600 to 1,200 minor units for the stated fixture, and whole-number multiplier values are normalized to scale 0 for stable BigDecimal equality. The corrected JUnit suite is awaiting a new CI run. Both loader adapters include a pending-sale journal and login recovery path, but the Sell System loader modules have not yet been rebuilt against this corrected snapshot. Run:

```bash
gradle --no-daemon :common:test :fabric:build :neoforge:build
sh scripts/verify-artifacts.sh
```

Then test the commands and feedback on both dedicated servers and singleplayer before adding Sell System to the player-facing README or release changelog.
