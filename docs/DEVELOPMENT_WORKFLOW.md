# NexGens Development Workflow

## 1. Current build profile

The active root build profile targets Minecraft 1.21.1 on Java 21 for Fabric and NeoForge. Future Minecraft releases require separate version-specific build profiles because Minecraft and loader APIs change between releases. See `VERSION_SUPPORT.md` for the 26.3 port references and status.

## 2. Requirements

- Git
- JDK 21 for the current Minecraft 1.21.1 profile
- Internet access for Gradle and loader dependency downloads
- A Minecraft 1.21.1 client and dedicated server for runtime testing

## 3. Validate resources and build

```bash
python scripts/validate-project.py
gradle --no-daemon :common:test
gradle --no-daemon :fabric:build :neoforge:build
sh scripts/verify-artifacts.sh
```

Expected artifact paths:

```text
fabric/build/libs/nexgens-fabric-0.0.2-BETA+mc1.21.1.jar
neoforge/build/libs/nexgens-neoforge-0.0.2-BETA+mc1.21.1.jar
```

## 4. Run client and server

```bash
gradle --no-daemon :fabric:runClient
gradle --no-daemon :fabric:runServer
gradle --no-daemon :neoforge:runClient
gradle --no-daemon :neoforge:runServer
```

## 5. Manual verification

- Confirm all ten dedicated Auto Generator blocks render with the obsidian base, glass surround and matching core.
- Confirm item display scale in GUI, ground, first-person and third-person views.
- Test every Auto Generator output list and production interval.
- Test all nine ordinary recipes with each supported glass type.
- Verify Netherite recipe counts, shift-click crafting, and disabled vanilla Crafter behavior.
- Test Overworld Stone/Cobblestone and Nether Basalt fluid interactions with Survival, Creative, Spectator and Hardcore players.
- Preserve obsidian behavior and test level scaling, weighted tables, min-levels and deepslate variants.
- Test storage, hopper/automation output, full-storage pause, owner/access behavior, Diamond Pickaxe breaking, save/reload, and singleplayer.

Record results as PASS, FAIL, or NOT RUN with loader and exact Minecraft version.

## 6. Build artifacts

`sh scripts/verify-artifacts.sh` checks the versioned Fabric and NeoForge JAR names, common classes, required loader metadata, all ten generator assets/recipes, and absence of removed Economy/Sell/Sellwand classes.

## 7. Do not widen version claims from metadata alone

Minecraft 26.3 needs a separate Java 25 build profile and loader adapter port. Intermediate versions also need version-specific code where their APIs diverge. Only update supported-version documentation after successful compilation and client/server testing for that exact target.
