# NexGens Development Workflow

## 1. Target

This branch has one supported build target: Minecraft 1.21.1, NeoForge 21.1.x, and Java 21. A separate `mc1.21.2` branch uses the same features with the matching NeoForge/Minecraft APIs. Fabric is not supported.

## 2. Requirements

- Git
- JDK 21
- Internet access for Gradle and NeoForge dependency downloads
- A Minecraft 1.21.1 NeoForge client and dedicated server for runtime testing

## 3. Validate, test, and build

```bash
python scripts/validate-project.py
sh scripts/verify-source.sh
gradle --no-daemon :common:test
gradle --no-daemon :neoforge:build
sh scripts/verify-artifacts.sh
```

Expected artifact:

```text
neoforge/build/libs/nexgens-neoforge-0.0.2-BETA+mc1.21.1.jar
```

## 4. Run client and server

```bash
gradle --no-daemon :neoforge:runClient
gradle --no-daemon :neoforge:runServer
```

## 5. Manual verification

- Confirm all ten dedicated Auto Generator blocks render with the obsidian base, glass surround, and matching core.
- Confirm item display scale in GUI, ground, first-person, and third-person views.
- Test every Auto Generator output list and rarity-scaled production interval. Confirm specialized generators use their listed per-generator production time, while the legacy Auto Cobble Nether Gens follows the server configuration.
- Test all nine ordinary recipes with each supported glass type.
- Verify Netherite recipe counts, shift-click crafting, and disabled vanilla Crafter behavior.
- Test Overworld Stone/Cobblestone and Nether Basalt fluid interactions with Survival, Creative, Spectator, and Hardcore players.
- Preserve obsidian behavior and test level scaling, weighted tables, minimum levels, and deepslate variants.
- Test storage, hopper/automation output, full-storage pause, owner/access behavior, Diamond Pickaxe breaking, save/reload, and singleplayer.

Record results as PASS, FAIL, or NOT RUN for Minecraft 1.21.1 NeoForge.

## 6. Build artifact

`sh scripts/verify-artifacts.sh` checks the NeoForge JAR name, shared classes, generator assets and recipes, NeoForge metadata, and mixin entries.
