# NexGens Development Workflow

## 1. Requirements

- Git
- JDK 21
- Internet access for the first Gradle and dependency download
- A Minecraft 1.21.1 client for manual tests
- A dedicated Minecraft 1.21.1 server for server-side tests

The repository bootstraps Gradle 8.10.2 through `gradlew` / `gradlew.bat`. The wrapper bootstrap downloads Gradle on first use; this repository does not bundle the Gradle distribution.

## 2. Clone and inspect

```bash
git clone <your-nexgens-repository-url>
cd NexGens
java -version
./gradlew --version
```

On Windows use `gradlew.bat` instead of `./gradlew`.

## 3. Validate resources, then build and test

Run the dependency-free metadata and recipe checks first:

```bash
python scripts/validate-project.py
```

Then run the shared unit tests and build both loader artifacts:

```bash
./gradlew --no-daemon clean :common:test :fabric:build :neoforge:build
```

Expected loader artifact paths:

```text
fabric/build/libs/nexgens-fabric-0.0.1-BETA+mc1.21.1.jar
neoforge/build/libs/nexgens-neoforge-0.0.1-BETA+mc1.21.1.jar
```

The version values are centralized in `gradle.properties`. Change `mod_version` and `minecraft_version` there; do not hand-edit copies in metadata or artifact names.

## 4. Run development environments

Fabric:

```bash
./gradlew :fabric:runClient
./gradlew :fabric:runServer
```

NeoForge:

```bash
./gradlew :neoforge:runClient
./gradlew :neoforge:runServer
```

Use the same Minecraft version on the client and server. For a dedicated server test, accept the EULA in the generated run directory and then restart the run task.

## 5. Inspect artifacts

Run the automated archive checks:

```bash
sh scripts/verify-artifacts.sh
```

You can also inspect the archives manually:

```bash
jar tf fabric/build/libs/nexgens-fabric-0.0.1-BETA+mc1.21.1.jar
jar tf neoforge/build/libs/nexgens-neoforge-0.0.1-BETA+mc1.21.1.jar
```

Confirm that the Fabric JAR contains `fabric.mod.json`, the NeoForge JAR contains `META-INF/neoforge.mods.toml`, and both contain `dev/nexgens/common/` classes. The GitHub Actions workflow performs the same basic archive checks after a successful build, including the shared Economy API and each loader's SavedData class.

## 6. Manual verification matrix before release

- Overworld: lava/water side contact produces eligible random ores; lava flowing downward into water is also covered.
- Obsidian: water meeting a lava source still produces vanilla obsidian.
- Level scaling: chance follows `min(max-chance, base-chance + level * chance-per-level)` and never consumes levels.
- Player selection: nearest survival/adventure player inside the configured radius is selected; no qualifying player means vanilla output.
- Weighted tables: minimum levels filter entries; custom block IDs resolve; missing IDs are warned and skipped.
- Ancient Debris: it never appears in the Overworld table, including when manually added to the config.
- Deepslate: eligible Overworld ore output below Y=0 uses a deepslate variant when one exists.
- Nether: soul-soil/blue-ice basalt generation uses the Nether table, including Ancient Debris at the configured level.
- Auto generator: owner/offline fallback, mode switching, interval, BLOCK/LOOT modes, Fortune, storage, hopper/pipe output and full-storage pause.
- GUI and access: owner/operator restrictions, storage is take-only, and menu closure does not duplicate or lose items.
- Block rules: diamond pickaxe requirement, creative/operator bypass, ownership and mode preservation, storage spill, explosion/piston behavior.
- Recipe, models, texture and creative tab.
- Save, stop, restart and reload: owner, mode, inventory and config remain correct.
- Economy Core: first join receives configured starting balance; `/balance` formats it; `/pay` atomically transfers funds; admin give/take/set works for online and cached offline profiles; zero set is accepted; insufficient funds and invalid decimals are rejected; disabled economy blocks transactions.
- Economy persistence: complete a transfer, save/stop the world, restart, and verify both accounts; verify balances still exist while both players are offline.
- Economy API: call read/deposit/withdraw/set/transfer on the server thread; verify off-thread calls are rejected and API discovery is cleared when the server stops.

Record each result as **PASS**, **FAIL**, or **NOT RUN** with loader, Minecraft version and test environment. Do not convert a source-level implementation into a runtime-tested claim.

## 7. Continuous integration

Every push and pull request runs shared unit tests, then builds Fabric and NeoForge and checks the expected JAR contents. A successful CI build proves compilation and archive structure only; it does not prove client/server gameplay behavior or mod compatibility.

## 8. Adding newer Minecraft targets

Minecraft 1.21.2+ changed internal APIs. Keep the 1.21.1 Java 21 target isolated. Add a dedicated version branch or versioned Gradle target for later releases, update dependencies and loader adapters there, then compile and launch that target before listing it as supported. Do not widen player-facing support claims based only on metadata ranges.


### Config load timing

Ore IDs are validated after registries are available: Fabric uses `ServerLifecycleEvents.SERVER_STARTED`, and NeoForge uses `ServerStartedEvent`. This allows IDs from other loaded mods to resolve before the ore table is cached. `/nexgens reload` re-runs both shared config loaders.

## Sell System development notes

The Sell System adds these configuration files under `config/nexgens/`:

- `sell.properties` — module toggle, multiplier cap, and player feedback channels.
- `sell-prices.properties` — prices keyed by namespaced item registry ID (for example `minecraft:raw_iron=0.50` or `mymod:crystal=2.00`). Price values use a period as the decimal marker independent of currency display formatting.
- `sell-player-multipliers.properties` — UUID-specific multiplier overrides.
- `sell-dimension-multipliers.properties` — full dimension IDs such as `minecraft:the_nether`.

Commands:

```text
/sell hand
/sell all
/worth
```

After adding item prices or changing sell settings, use `/nexgens reload`. Active event multipliers are supplied through the public `NexGensSellApi`; the Timed Events module will manage them in a later milestone.

Sell System verification should include unpriced and modded items, multiple stacks of the same item, fractional multipliers, the multiplier cap, each feedback toggle, reload behavior, and sale persistence across server restart. Player armor and offhand are intentionally excluded from `/sell all`.

Each sale uses `EconomySavedData` as a pending transaction journal. The journal stores the post-sale player inventory snapshot and payout before applying the snapshot. The adapter saves the changed player inventory before completing the world-data transaction. If a process stops in between, the join hook reapplies the saved snapshot and commits the payout once. Test crashes at each boundary on a disposable world before relying on this recovery path in production.
