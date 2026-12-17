package dev.nexgens.common;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

class AutoGeneratorConfigLoaderTest {
    @Test
    void createsDefaultsAndLoadsThem() throws Exception {
        var dir = Files.createTempDirectory("nexgens-auto-config");
        var settings = AutoGeneratorConfigLoader.load(dir, ignored -> fail("Unexpected warning"));
        assertEquals(20, settings.intervalTicks());
        assertEquals(AutoGeneratorSettings.OutputMode.BLOCK, settings.outputMode());
        assertEquals(AutoGeneratorSettings.AccessMode.OWNER_ONLY, settings.accessMode());
        assertTrue(Files.exists(dir.resolve("nexgens/auto-generator.properties")));
    }

    @Test
    void invalidValuesFallbackWithoutCrashing() throws Exception {
        var dir = Files.createTempDirectory("nexgens-auto-config-invalid");
        AutoGeneratorConfigLoader.load(dir, ignored -> { });
        var file = dir.resolve("nexgens/auto-generator.properties");
        Files.writeString(file, "enabled=maybe\ninterval-ticks=0\noutput-mode=UNKNOWN\nfortune-level=99\n");
        var warnings = new java.util.ArrayList<String>();
        var settings = AutoGeneratorConfigLoader.load(dir, warnings::add);
        assertTrue(settings.enabled());
        assertEquals(20, settings.intervalTicks());
        assertEquals(AutoGeneratorSettings.OutputMode.BLOCK, settings.outputMode());
        assertEquals(0, settings.fortuneLevel());
        assertEquals(4, warnings.size());
    }
}
