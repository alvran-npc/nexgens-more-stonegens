# NexGens Development Workflow

## Requirements

- Java 21
- Gradle wrapper or Gradle 8.10.2
- Minecraft 1.21.1 dependencies available from the configured Maven repositories

## Build and Test

```bash
gradle --no-daemon :common:test
gradle --no-daemon :fabric:build :neoforge:build
sh scripts/verify-artifacts.sh
```

## Run Development Instances

```bash
gradle --no-daemon :fabric:runClient
gradle --no-daemon :fabric:runServer
gradle --no-daemon :neoforge:runClient
gradle --no-daemon :neoforge:runServer
```

## Expected Release Artifacts

```text
fabric/build/libs/nexgens-fabric-0.0.1+mc1.21.1.jar
neoforge/build/libs/nexgens-neoforge-0.0.1+mc1.21.1.jar
```

## Release Verification

Run the artifact verifier after both loader builds. It checks the artifact filenames and required mod resources. Test both loaders in a development client and server before declaring a release build verified.

## Runtime Test Matrix

Test Overworld Cobblestone and Stone generation, Nether Basalt generation, level-scaled chance, minimum-level ore selection, Ancient Debris exclusion from Overworld, deepslate variants, no-player fallback, and all supported player game modes. Also test Auto Cobble Nether Gens modes, owner/offline-owner XP, storage, hopper output, full-storage pause, BLOCK/LOOT output, break restrictions, recipe, and world save/reload.
