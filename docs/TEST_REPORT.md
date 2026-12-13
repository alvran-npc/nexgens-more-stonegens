# NexGens Test Report

## Current source snapshot

- Mod version: `0.0.1-BETA`
- Minecraft target: `1.21.1`
- Java target: `21`
- Current milestone: Part B — Sell System

## Latest maintainer CI result (before the current test correction)

The maintainer ran:

```bash
gradle --no-daemon :common:test
```

The following stages completed successfully:

- `:common:compileJava`
- `:common:compileTestJava`
- `:common:testClasses`

JUnit reported 26 tests, with 2 failures in `SellSystemTest`:

1. `appliesPlayerDimensionAndEventMultipliersAndRespectsCap` expected `600` minor units. The fixture uses 4 items, a unit price of 50 minor units, and multipliers `2 × 1.5 × 2 = 6`; the mathematically correct payout is `4 × 50 × 6 = 1,200`. The assertion has been corrected to `1_200` and documents the calculation.
2. `appliesTheCapAfterAllMultipliersIncludingFractionalOverrides` compared `BigDecimal` using scale-sensitive equality. The effective value was numerically 10 but its stripped representation could use a negative scale (scientific notation). `effectiveMultiplier` now returns whole-number values at scale 0 (for example `10`, not `1E+1`) while preserving fractional precision.

**These two corrections are in the current source snapshot, but the JUnit suite has not yet been rerun in the maintainer's Gradle environment. Do not mark `:common:test` as passing until the next CI result confirms it.**

## Checks performed in this environment after the corrections

| Check | Result | Notes |
|---|---|---|
| Compile all `common/src/main/java` sources | PASS | `javac --release 21 -encoding UTF-8` |
| Sell pricing / multiplier smoke harness | PASS | 11 assertions, including correct 1,200-minor-unit payout |
| Whole-number multiplier normalization | PASS | Exact scale-0 `BigDecimal("10")` equality verified |
| Project static validation | PASS | `scripts/validate-project.py` completed successfully |
| Namespaced item price parsing | PASS | Verified `minecraft:raw_iron` and `examplemod:crystal` IDs |
| Dimension multiplier persistence | PASS | Verified `minecraft:the_nether` key retains its namespace colon |
| Player multiplier persistence | PASS | Verified UUID override file write |
| Multiplicative player/dimension/event stacking | PASS | Verified 6x example |
| Multiplier cap | PASS | Verified cap after all factors, including fractional factors below 1 |
| Event multiplier removal | PASS | Verified independent removal |
| Unknown/unpriced items | PASS | No quote is created for unpriced items |
| Small payout rounding | PASS | Zero-minor-unit sale is rejected; positive minor-unit payout rounds down |
| Sale transaction journal source checks | PASS | Static checks cover both loader journal paths and server-thread guards |
| Shell verifier syntax | PASS | `sh -n scripts/verify-artifacts.sh` |
| GitHub Actions workflow YAML | PASS | Parsed successfully with PyYAML |

## Not verified in this environment

| Check | Result | Notes |
|---|---|---|
| `:common:test` after the two corrections | NOT RUN | JUnit dependencies/Gradle distribution cannot be fetched in this environment |
| Fabric `compileJava` / `build` | NOT RUN | Gradle wrapper download failed because DNS could not resolve `services.gradle.org` |
| NeoForge `compileJava` / `build` | NOT RUN | Gradle wrapper download failed because DNS could not resolve `services.gradle.org` |
| `/sell hand`, `/sell all`, `/worth` in game | NOT RUN | Loader runtime unavailable |
| Chat/action-bar/title/sound feedback | NOT RUN | Client/server runtime unavailable |
| Config reload in game | NOT RUN | Runtime test pending |
| Sell API integration from a separate mod | NOT RUN | API source and documentation are included |
| Abrupt-crash recovery at each sale transaction boundary | NOT RUN | Journal and join-recovery code are present; a disposable-world crash test is required |
| Sale persistence across normal server restart | NOT RUN | Must be checked on both loader servers |

## Local Gradle attempt

Command attempted after applying the corrections:

```bash
./gradlew --no-daemon :common:test
```

The wrapper could not download Gradle 8.10.2 in this environment:

```text
curl: (6) Could not resolve host: services.gradle.org
```

This is an environment/network blocker. It is not a successful JUnit run and is not evidence of a loader build.

## Required next CI command

```bash
gradle --no-daemon :common:test
```

After the JUnit suite passes, run:

```bash
gradle --no-daemon :common:test :fabric:build :neoforge:build
sh scripts/verify-artifacts.sh
```

Then test sales with unpriced items, modded items, multiple stacks, fractional multipliers, cap behavior, each feedback toggle, reload, and server restart. To verify transaction recovery, terminate a disposable test server at each point after the journal is written, after the inventory save, and during completion; reconnect the affected player and confirm sold items are not restored and payout is credited exactly once.
