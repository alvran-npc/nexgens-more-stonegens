# Development Workflow

- Keep gameplay behavior and feature changes in `common` or the shared NeoForge core.
- Add compatibility differences only under `neoforge/src/compat/<band>/java`.
- Add version-dependent recipe data under the selected version resource overlay when the vanilla data format differs.
- Run `bash ./gradlew --no-daemon -Pmc_profile=mc1_21_1 :common:test :neoforge:build` for Minecraft 1.21.1.
- Run `bash ./gradlew --no-daemon -Pmc_profile=mc1_21_11 :common:test :neoforge:build` for Minecraft 1.21.11.
- The GitHub Actions matrix builds exactly these two profiles and packages successful JARs into one ZIP with one folder per Minecraft version.

## Build and release packaging

- The repository has one `main` branch and one shared feature implementation.
- Supported exact Minecraft targets in this release are 1.21.1 and 1.21.11 only.
- Minecraft 1.21.2–1.21.10 are not in the current build matrix.
- Select an exact Minecraft patch with `-Pmc_profile=mc1_21_1` or `-Pmc_profile=mc1_21_11`; the profile selects one NeoForge API adapter and the matching resource format.
- CI builds and validates both configured profiles independently.
- The release job runs only after both builds succeed. It creates one ZIP with this layout:

```text
Minecraft-1.21.1/NexGens-0.0.2-BETA-MC1.21.1-NeoForge.jar
Minecraft-1.21.11/NexGens-0.0.2-BETA-MC1.21.11-NeoForge.jar
```

- `scripts/verify-release-package.sh` checks that the final ZIP has exactly these two version folders and one correctly named JAR in each.
- Do not treat a source-validation pass or a packaging simulation with placeholder files as proof that a real NeoForge JAR compiled. Only a successful version-specific CI build verifies that profile.

## Gradle Wrapper Permissions

GitHub Actions repairs wrapper permission after checkout (`chmod +x gradlew`) and invokes it through `bash ./gradlew`. Source verification also repairs the permission before checking it. This avoids exit code 126 when source archives do not preserve Git's executable-file mode.
