# NexGens Development Workflow

## 1. Build profiles

NexGens has one Minecraft profile per patch from 1.21.1 through 1.21.11. The default root profile is `mc1_21_1`; select another patch with `-Pmc_profile=mc1_21_x`. Fabric and NeoForge are built independently for each selected profile. API-specific source adapters are included automatically by the selected profile.

Minecraft 26.x is outside this update. It requires its own non-obfuscated toolchain and Java 25 setup, but loader-independent generator logic can remain shared. See `VERSION_SUPPORT.md` for the compatibility boundaries and current verification status.

## 2. Requirements

- Git
- JDK 21 for Minecraft 1.21.1–1.21.11
- Gradle 9.2.1 (the lightweight `gradlew` script reads the distribution URL from `gradle/wrapper/gradle-wrapper.properties`)
- Internet access for Gradle, Minecraft, Fabric, and NeoForge dependency downloads
- A client and dedicated server matching the selected Minecraft profile for runtime testing

## 3. Validate resources and build

```bash
sh scripts/verify-source.sh
./gradlew --no-daemon -Pmc_profile=mc1_21_11 :common:test :fabric:build :neoforge:build
sh scripts/verify-artifacts.sh all mc1_21_11
```

Select any profile from `build-profiles/`, for example `mc1_21_2`, `mc1_21_6`, or `mc1_21_11`. For separate loader builds, replace the Gradle tasks with `:fabric:build` or `:neoforge:build` and pass the matching loader/profile to the artifact verifier.

When updating an older extracted project in place, `verify-source.sh` automatically removes only the obsolete `NetheriteAutoGeneratorRecipe.java` files under `fabric/src/main/java/.../recipe/` and `neoforge/src/main/java/.../recipe/`. The active recipe implementations live in version-specific `src/compat` overlays. Other files are not removed by this cleanup.

Expected artifact naming pattern:

```text
fabric/build/libs/nexgens-fabric-0.0.2-BETA+mc<MINECRAFT_VERSION>.jar
neoforge/build/libs/nexgens-neoforge-0.0.2-BETA+mc<MINECRAFT_VERSION>.jar
```

## 4. Run client and server

```bash
./gradlew --no-daemon -Pmc_profile=mc1_21_11 :fabric:runClient
./gradlew --no-daemon -Pmc_profile=mc1_21_11 :fabric:runServer
./gradlew --no-daemon -Pmc_profile=mc1_21_11 :neoforge:runClient
./gradlew --no-daemon -Pmc_profile=mc1_21_11 :neoforge:runServer
```

Change `mc_profile` to the exact target before running or testing a different release.

## 5. Manual verification

- Confirm all ten dedicated Auto Generator blocks render with the obsidian base, glass surround, and matching core.
- Confirm item display scale in GUI, ground, first-person, and third-person views.
- Test every Auto Generator output list and production interval.
- Test all nine ordinary recipes with each supported glass type.
- Verify Netherite recipe counts, shift-click crafting, and disabled vanilla Crafter behavior.
- Test Overworld Stone/Cobblestone and Nether Basalt fluid interactions with Survival, Creative, Spectator, and Hardcore players.
- Preserve obsidian behavior and test level scaling, weighted tables, minimum levels, and deepslate variants.
- Test storage, hopper/automation output, full-storage pause, owner/access behavior, Diamond Pickaxe breaking, save/reload, and singleplayer.

Record results as PASS, FAIL, or NOT RUN with the loader and exact Minecraft version.

## 6. Build artifacts

```bash
sh scripts/verify-artifacts.sh fabric mc1_21_11
sh scripts/verify-artifacts.sh neoforge mc1_21_11
```

The artifact verifier checks versioned Fabric/NeoForge JAR names, common classes, required loader metadata, all ten generator assets and recipes, and absence of removed Economy/Sell/Sellwand classes.

## 7. Do not widen version claims from metadata alone

A configured profile and CI entry do not prove compatibility. All 22 build jobs must succeed and each version/loader pair needs client and dedicated-server testing before it is advertised as fully supported.
