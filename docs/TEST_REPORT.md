# NexGens Update Test Report

## Environment
- Java runtime: OpenJDK 21.0.12.1
- Target: Minecraft 1.21.1, Fabric and NeoForge
- User confirmation: the prior Part A source revision built without errors and was playable.
- Local Gradle availability: no system Gradle executable; wrapper distribution download unavailable because DNS resolution for `services.gradle.org` fails.

## Checks passed for this source snapshot

| Check | Result | Details |
|---|---|---|
| Common module compilation | PASS | All 17 common Java main-source files compiled with `javac --release 21`. |
| Economy Core smoke checks | PASS | 23 standalone assertions covered UTF-8 currency config, currency parsing/formatting, strict grouped values, decimal precision, zero-value set semantics, starting balances, invalid-config fallback, account creation, deposits, transfers, withdrawals, insufficient funds, balance reset, and disabled-economy transaction guards. |
| Static project validation | PASS | 82 dependency-free checks cover metadata, the required six README sections, recipe, resources, render shape, item lore/transforms, GUI style, economy commands/adapters, and persistence flush declarations. |
| JSON resources | PASS | All project JSON resources parsed successfully. |
| NeoForge metadata | PASS | TOML parsed and version placeholders checked. |
| PNG assets | PASS | Original model textures were checked for valid PNG signatures and matching Fabric/NeoForge copies. |
| Recipe | PASS | Fabric and NeoForge recipe definitions match the required 3x3 recipe. |
| Common API | PASS | Economy API, ledger, config parser, and money utilities compile on Java 21. |

## Checks pending for this source snapshot

| Check | Result | Details |
|---|---|---|
| Fabric Gradle build | NOT RUN | No Gradle executable is installed locally and wrapper distribution DNS resolution fails. |
| NeoForge Gradle build | NOT RUN | Same environment limitation. |
| World SavedData load/save and restart | NOT RUN | Requires a live Minecraft server. Economy changes mark SavedData dirty and request an immediate overworld data-storage save. |
| `/balance` and `/pay` | NOT RUN | Source command registration is present; command parsing and player transfer need server runtime tests. |
| `/nexgens eco give|take|set` | NOT RUN | Source supports online names and cached offline profiles; test with live online/offline accounts. |
| Public API integration | NOT RUN | The common API compiles; a separate mod integration test has not been run. |
| Auto Generator visual scale/lore/rendering | NOT RUN | Static model and component checks pass; test in both clients. |
| Full Part A gameplay regression matrix | NOT RUN on this revised source | The previous Part A revision was confirmed complete by the maintainer; retest this exact updated archive before release. |

## Release decision

Economy Core is implemented in source and its common logic passes Java compilation and standalone smoke checks. The Fabric/NeoForge adapters and the visual refinements are not yet Gradle-build-verified in this environment. Do not mark this source revision build-clean until both loader builds pass.

## CI verifier permission fix

- GitHub Actions now invokes the archive verifier with `sh scripts/verify-artifacts.sh`, so the CI step does not depend on Git preserving the executable bit.
- Local development instructions use the same explicit `sh` invocation; the script also retains mode `100755` for direct local execution where supported.
- Shell syntax validation (`sh -n`): PASS.
- Workflow YAML parse and verifier-command assertion: PASS.
- Verifier invocation against synthetic JAR archives containing the expected entry names: PASS. This verifies script execution and its path/name checks only; it is not a build of the actual Fabric or NeoForge artifacts.
