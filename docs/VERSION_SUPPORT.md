# Version Support

The 0.0.3 source currently contains NeoForge only. No Fabric module or Fabric artifact is included.

Configured NeoForge build profiles:
- Minecraft `1.21.1` via `-Pmc_profile=mc1_21_1` (NeoForge 21.1.244, Java 21).
- Minecraft `1.21.11` via `-Pmc_profile=mc1_21_11` (NeoForge 21.11.48, Java 21).

These are configured targets, not verified support. A profile is considered verified only after its exact JAR compiles, passes `scripts/verify-artifacts.sh`, and is tested in game. Minecraft 1.21.2 through 1.21.10 are excluded.
