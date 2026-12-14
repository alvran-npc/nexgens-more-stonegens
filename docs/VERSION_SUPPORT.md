# Version Support

This is one `main` branch for NexGens. Gameplay and feature logic is shared in `common` and the shared NeoForge core. Version-specific NeoForge adapters are selected by `-Pmc_profile`.

Supported exact profiles for this release:
- `1.21.1` via `-Pmc_profile=mc1_21_1` (NeoForge 21.1.244).
- `1.21.11` via `-Pmc_profile=mc1_21_11` (NeoForge 21.11.48).

Only these two exact Minecraft versions are included. Minecraft 1.21.2 through 1.21.10 are not part of this build matrix or release package.

Each profile is built into a different JAR. The release packaging workflow places each JAR in its own `Minecraft-<version>/` directory inside a combined ZIP. A configured profile is not considered verified support until its NeoForge build succeeds in CI.
