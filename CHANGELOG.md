# Changelog

## 0.0.2-BETA
### Mod Changes
- Minecraft version update: this `mc1.21.2` branch targets Minecraft 1.21.2 only, using NeoForge 21.2.1-beta. The main branch remains Minecraft 1.21.1 NeoForge.
- Restricted this branch to Minecraft 1.21.2 with NeoForge only.
- Updated NeoForge registration, block interaction, block entity type, recipe serializer, Crafter hook, and crafting ingredient JSON formats for Minecraft 1.21.2.
- Corrected the Netherite Auto Generator output pool to Ancient Debris and Netherite Scrap.
- Restored Auto Cobble Nether Gens as a separate craftable and creative-tab choice alongside the dedicated resource generators.
- Improved glass casing texture mapping so the glass panels show the full glass texture; the Netherite casing now uses the tinted-glass texture.
- Added rarity-based production times for dedicated Auto Generators: rarer resources take longer to appear in storage.
- Kept the original Auto Cobble Nether Gens on the server-configured generation interval.
- Reworked portable Auto Generators into dedicated resource-specific generator types.
- Auto Generator blocks now use an obsidian pedestal, glass casing, and a visible resource core.
- Updated the generator item names and descriptions for the dedicated variants.

### New Features
- Added Stone Auto Generator for Stone, Cobblestone, Granite, Andesite, Diorite, Cobbled Deepslate, and Deepslate.
- Added Coal, Iron, Copper, Gold, Diamond, Emerald, Lapis, and Amethyst Auto Generators.
- Added Netherite Auto Generator producing Ancient Debris and Netherite Scrap.
- Added per-generator output intervals: Stone 1s, Coal 2s, Copper 3s, Iron 4s, Lapis 6s, Gold 8s, Amethyst 10s, Diamond 15s, Emerald 20s, and Netherite 60s.
- Added a counted Netherite Auto Generator crafting recipe requiring four Netherite Blocks in each side slot and two Diamond Auto Generators in the center.
- Added recipe protection so the counted Netherite recipe cannot be exploited through the vanilla Crafter.

### New Recipes
- Auto Cobble Nether Gens (retained as a separate choice).
- Stone Auto Generator.
- Coal Auto Generator.
- Iron Auto Generator.
- Copper Auto Generator.
- Gold Auto Generator.
- Diamond Auto Generator.
- Emerald Auto Generator.
- Lapis Auto Generator.
- Amethyst Auto Generator.
- Netherite Auto Generator.

## 0.0.1
### Mod Changes
- Initial stable release. This release was not a beta version.
- Stone and Basalt generators select the nearest online player in range regardless of game mode, including Creative and Spectator. Hardcore worlds are included.

### New Features
- Level-based Overworld Stone and Cobblestone ore generation.
- Level-based Nether Basalt ore generation, including Ancient Debris at its configured minimum level.
- Portable Auto Cobble Nether Gens with Cobble and Nether modes.
- Configurable ore tables, chance scaling, generation interval, output mode, and access settings.
- Generator dashboard, internal storage, and automatic output to containers below the machine.

### New Recipes
- Auto Cobble Nether Gens.
