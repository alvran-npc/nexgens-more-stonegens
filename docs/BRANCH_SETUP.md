# Publishing the Minecraft 1.21.2 Branch

This source package is intended for the Git branch `mc1.21.2`. Keep the existing `main` branch pinned to Minecraft 1.21.1 NeoForge.

The two branches intentionally carry the same NexGens features and balance: generator types, output pools, production intervals, recipes, models, storage, dashboard, and configuration. The 1.21.2 branch changes only files required by the Minecraft/NeoForge 1.21.2 APIs, metadata, recipe JSON format, and branch-specific build settings.

To apply this package in a Git checkout:

```bash
git switch -c mc1.21.2
# Replace the working tree with the contents of this branch source package.
# Keep .git/ intact.

sh scripts/verify-source.sh
gradle --no-daemon :common:test
gradle --no-daemon :neoforge:build
```

Do not copy a built JAR between `main` and `mc1.21.2`. Each branch produces a JAR for its exact Minecraft version.
