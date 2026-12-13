# NexGens Test Report

## Current source snapshot

- Mod version: `0.0.1-BETA`
- Minecraft target: `1.21.1`
- Java used for common compilation: `21.0.12`
- Current milestone: Part B — Sell System

## Checks performed in this environment

| Check | Result | Notes |
|---|---|---|
| Compile all `common/src/main/java` sources | PASS | `javac --release 21` |
| Sell pricing / multiplier smoke harness | PASS | 11 assertions |
| Namespaced item price parsing | PASS | Verified `minecraft:raw_iron` and `examplemod:crystal` IDs |
| Dimension multiplier persistence | PASS | Verified `minecraft:the_nether` key retains its namespace colon |
| Player multiplier persistence | PASS | Verified UUID override file write |
| Multiplicative player/dimension/event stacking | PASS | Verified 6x example |
| Multiplier cap | PASS | Verified cap is applied after all factors, including fractional factors below 1 |
| Event multiplier removal | PASS | Verified independent removal |
| Unknown/unpriced items | PASS | No quote is created for unpriced items |
| Small payout rounding | PASS | Zero-minor-unit sale is rejected; positive minor-unit payout rounds down |
| Sale transaction journal source checks | PASS | Static checks confirm both loaders persist post-sale inventory snapshots, enforce server-thread access, and recover them on player login |
| JSON/TOML and project static validation | PASS | 101 static checks |
| Shell verifier syntax | PASS | `sh -n scripts/verify-artifacts.sh` |
| GitHub Actions workflow YAML | PASS | Parsed successfully with PyYAML |

## Not verified in this environment

| Check | Result | Notes |
|---|---|---|
| `:common:test` with JUnit 5 | NOT RUN | Gradle executable/dependencies are not available in this environment |
| Fabric `compileJava` / `build` | NOT RUN | Gradle distribution download failed because DNS could not resolve `services.gradle.org` |
| NeoForge `compileJava` / `build` | NOT RUN | Gradle distribution download failed because DNS could not resolve `services.gradle.org` |
| `/sell hand`, `/sell all`, `/worth` in game | NOT RUN | Loader runtime unavailable |
| Chat/action-bar/title/sound feedback | NOT RUN | Client/server runtime unavailable |
| Config reload in game | NOT RUN | Runtime test pending |
| Sell API integration from a separate mod | NOT RUN | API source and documentation are included |
| Abrupt-crash recovery at every sale transaction boundary | NOT RUN | Journal and join-recovery code are present; a disposable-world crash test is still required |
| Sale persistence across normal server restart | NOT RUN | Must be checked on both loader servers |

## Build attempt

Command attempted:

```bash
./gradlew --no-daemon :common:test :fabric:build :neoforge:build
```

The wrapper could not download Gradle 8.10.2 in this environment:

```text
curl: (6) Could not resolve host: services.gradle.org
```

This is an environment/network blocker, not a successful loader build. Do not treat common compilation or static validation as proof that Fabric and NeoForge adapters compile or that sale commands work in a live game.

## Manual validation commands

```bash
javac --release 21 -encoding UTF-8 -d /tmp/nexgens-common-classes $(find common/src/main/java -name '*.java')
gradle --no-daemon :common:test :fabric:build :neoforge:build
sh scripts/verify-artifacts.sh
```

Then test sales with unpriced items, modded items, multiple stacks, fractional multipliers, cap behavior, each feedback toggle, reload, and server restart. To verify transaction recovery, terminate a disposable test server at each point after the journal is written, after the inventory save, and during completion; reconnect the affected player and confirm the sold items are not restored and the payout is credited exactly once.
