# Development Workflow

- Keep gameplay behavior and feature changes in `common` or the shared NeoForge core.
- Add compatibility differences only under `neoforge/src/compat/<band>/java`.
- Add version-dependent recipe data under `neoforge/src/compat/mc1_21_2_plus/resources` when the vanilla data format changes.
- Run `./gradlew --no-daemon -Pmc_profile=mc1_21_1 :common:test :neoforge:build` for the baseline.
- The GitHub Actions matrix builds all configured profiles and packages successful JARs into one ZIP with one folder per Minecraft version.


## Build and release packaging

- The repository has one `main` branch and one shared feature implementation.
- Select an exact Minecraft patch with `-Pmc_profile=mc1_21_x`; the profile selects one NeoForge API adapter and the matching resource format.
- CI builds and validates each of the eleven profiles independently.
- The release job runs only after all eleven builds succeed. It creates one ZIP with this layout:

```text
Minecraft-1.21.1/NexGens-0.0.2-BETA-MC1.21.1-NeoForge.jar
Minecraft-1.21.2/NexGens-0.0.2-BETA-MC1.21.2-NeoForge.jar
...
Minecraft-1.21.11/NexGens-0.0.2-BETA-MC1.21.11-NeoForge.jar
```

- `scripts/verify-release-package.sh` checks that the final ZIP has exactly eleven version folders and one correctly named JAR in each.
- Do not treat a source-validation pass or a packaging simulation with placeholder files as proof that a real NeoForge JAR compiled. Only a successful version-specific CI build verifies that profile.


## Gradle Wrapper Permissions

GitHub Actions repairs the wrapper permission after checkout (`chmod +x gradlew`) and invokes it through `bash ./gradlew`. This avoids exit code 126 when a source ZIP is uploaded through a workflow that does not preserve Git's executable-file mode. Keep the `gradlew` file executable in the repository as well.
