# NexGens Update Implementation Status

This document separates source implementation from build and gameplay verification.

## Target
- Mod version: `0.0.1-BETA`
- Minecraft target: `1.21.1`
- Java: `21`
- Loaders: Fabric and NeoForge

## Requested finishing changes

| Request | Source status | Verification |
|---|---|---|
| Replace flat cube appearance with an actual 3D block model | Implemented in both loaders using 13 cuboid elements and four original textures | JSON/PNG validation passed; in-game render check pending |
| Improve the Auto Generator GUI | Implemented as a larger six-row dashboard with a framed layout, separated owner/level/chance/interval/status information, and distinct controls | Source/static checks passed; in-game interaction and visual check pending |
| Output raw resources instead of ore blocks in Auto Generator BLOCK mode | Implemented through common `ResourceDropResolver`; coal stays coal, metals become raw resources, and common gems/materials become their resource items | Common Java compilation and 17 smoke assertions passed; loader integration/runtime pending |
| Fix Overworld stone/cobblestone generator hook | Fabric mixins now inspect the completed `LiquidBlock.shouldSpreadLiquid` and downward `LavaFluid.spreadTo` results; NeoForge uses `FluidPlaceBlockEvent` | Static hook checks passed; loader build and gameplay test pending |
| Fix Nether basalt generator hook | Uses the same post-conversion hooks/event path and shared Nether decision engine | Static hook checks passed; gameplay test pending |
| Keep Obsidian vanilla | Shared transform only changes cobblestone, stone, and basalt | Static source inspection; runtime test pending |

## Important chance behavior

The requested defaults remain unchanged: `base-chance=0`, `chance-per-level=0.3`, and `max-chance=30`. Therefore a player at XP level 0 has a 0% ore chance, level 10 has 3%, level 50 has 15%, and level 100 or above is capped at 30%. A successful fluid conversion can still remain vanilla stone/cobblestone/basalt because the chance roll can fail. For a meaningful test, use a high-level Survival/Adventure player within the configured 16-block radius and repeat several generator conversions.

## Previous Part A status

The project maintainer previously confirmed that the previous Part A source built without errors on Fabric and NeoForge. The new model, GUI, BLOCK output mapping, and fluid-hook changes in this revision have not yet been recompiled because Gradle could not be downloaded in this environment. Do not treat the previous build confirmation as a build result for this revised source.

## Part B

Part B has not been started.
