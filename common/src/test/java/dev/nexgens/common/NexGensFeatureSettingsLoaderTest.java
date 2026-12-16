package dev.nexgens.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NexGensFeatureSettingsLoaderTest {
    @TempDir Path tempDir;

    @Test
    void createsSafeDefaults() throws Exception {
        List<String> warnings = new ArrayList<>();
        NexGensFeatureSettings settings = NexGensFeatureSettingsLoader.load(tempDir, warnings::add);
        assertTrue(settings.silkTouchSpawners());
        assertFalse(settings.silkTouchSpawnerExperience());
        assertTrue(settings.anvilRestoreEnabled());
        assertEquals("minecraft:iron_block", settings.anvilRepairItem());
        assertEquals(1, settings.anvilItemsConsumedPerStage());
        Path generatedConfig = tempDir.resolve("nexgens/features.properties");
        assertTrue(Files.isRegularFile(generatedConfig));
        String contents = Files.readString(generatedConfig, StandardCharsets.UTF_8);
        assertTrue(contents.contains("# Allow a Netherite Pickaxe with Silk Touch to collect vanilla spawners."));
        assertTrue(contents.contains("# Number of repair items consumed for each anvil restoration stage (1-64)."));
        assertTrue(warnings.isEmpty());
    }

    @Test
    void appendsMissingKeysWithoutOverwritingExistingValues() throws Exception {
        Path config = tempDir.resolve("nexgens/features.properties");
        Files.createDirectories(config.getParent());
        Files.writeString(config, "# Keep this custom value\nsilk-touch-spawners=false\ncustom-note=keep-me\n",
                StandardCharsets.UTF_8);

        NexGensFeatureSettings settings = NexGensFeatureSettingsLoader.load(tempDir, ignored -> { });
        String updated = Files.readString(config, StandardCharsets.UTF_8);
        assertFalse(settings.silkTouchSpawners());
        assertTrue(settings.anvilRestoreEnabled());
        assertTrue(updated.contains("silk-touch-spawners=false"));
        assertTrue(updated.contains("custom-note=keep-me"));
        assertTrue(updated.contains("anvil-restore.repair-item=minecraft:iron_block"));
        assertTrue(updated.contains("# Allow damaged and chipped anvils to be repaired one stage at a time."));
        assertEquals(1, updated.lines().filter(line -> line.startsWith("silk-touch-spawners=")).count());
    }

    @Test
    void invalidValuesUseDefaultsAndEmitWarnings() throws Exception {
        Path config = tempDir.resolve("nexgens/features.properties");
        Files.createDirectories(config.getParent());
        Files.writeString(config, "silk-touch-spawners=maybe\nanvil-restore.items-consumed-per-stage=99\n",
                StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        NexGensFeatureSettings settings = NexGensFeatureSettingsLoader.load(tempDir, warnings::add);
        assertTrue(settings.silkTouchSpawners());
        assertEquals(1, settings.anvilItemsConsumedPerStage());
        assertEquals(2, warnings.size());
    }
}
