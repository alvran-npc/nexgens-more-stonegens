# Version Support

This is one main branch for NexGens. Gameplay and feature logic is shared in `common` and the shared NeoForge core. Version-specific NeoForge adapters are selected by `-Pmc_profile`.

Configured exact profiles:
- `1.21.1` via `-Pmc_profile=mc1_21_1` (NeoForge 21.1.244).
- `1.21.2` via `-Pmc_profile=mc1_21_2` (NeoForge 21.2.1-beta).
- `1.21.3` via `-Pmc_profile=mc1_21_3` (NeoForge 21.3.100).
- `1.21.4` via `-Pmc_profile=mc1_21_4` (NeoForge 21.4.161).
- `1.21.5` via `-Pmc_profile=mc1_21_5` (NeoForge 21.5.101).
- `1.21.6` via `-Pmc_profile=mc1_21_6` (NeoForge 21.6.20-beta).
- `1.21.7` via `-Pmc_profile=mc1_21_7` (NeoForge 21.7.25-beta).
- `1.21.8` via `-Pmc_profile=mc1_21_8` (NeoForge 21.8.57).
- `1.21.9` via `-Pmc_profile=mc1_21_9` (NeoForge 21.9.16-beta).
- `1.21.10` via `-Pmc_profile=mc1_21_10` (NeoForge 21.10.64).
- `1.21.11` via `-Pmc_profile=mc1_21_11` (NeoForge 21.11.48).

Each profile is built into a different JAR. The release packaging workflow places each JAR in its own `Minecraft-<version>/` directory inside a combined ZIP. A configured profile is not considered verified support until its NeoForge build succeeds in CI.
