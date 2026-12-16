package dev.nexgens.common;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Loads machine settings, appending absent keys without replacing existing values. */
public final class NexGensMachineSettingsLoader {
    private static final String FILE_NAME = "machines.properties";
    private NexGensMachineSettingsLoader() { }

    public static NexGensMachineSettings load(Path configDirectory, Consumer<String> warnings) {
        Map<String, String> defaults = defaults();
        Path file = configDirectory.resolve("nexgens").resolve(FILE_NAME);
        Properties p = new Properties();
        try {
            Files.createDirectories(file.getParent());
            appendMissing(file, defaults);
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { p.load(reader); }
        } catch (IOException ex) {
            warnings.accept("Could not read " + file + ": " + ex.getMessage() + ". Using machine defaults.");
            return NexGensMachineSettings.defaults();
        }

        NexGensMachineSettings d = NexGensMachineSettings.defaults();
        return new NexGensMachineSettings(
                bool(p, "power-required", d.powerRequired(), warnings),
                integer(p, "power-per-cycle", d.powerPerCycle(), 1, 1_000_000, warnings),
                integer(p, "power-multiplier", d.powerMultiplier(), 1, 1_000_000, warnings),
                integer(p, "power-link-max-distance", d.maxLinkDistance(), 1, 256, warnings),
                integer(p, "power-link-max-generators", d.maxGeneratorsPerCore(), 1, 1024, warnings),
                integer(p, "generator-max-durability", d.maxGeneratorDurability(), 1, 10_000_000, warnings),
                id(p, "generator-repair-item", d.generatorRepairItem(), warnings),
                decimal(p, "generator-heat-per-cycle", d.heatPerCycle(), 0, 1000, warnings),
                decimal(p, "generator-max-heat", d.maxHeat(), 1, 1_000_000, warnings),
                integer(p, "generator-overheat-seconds", d.overheatTicks() / 20, 1, 86_400, warnings) * 20,
                decimal(p, "generator-idle-cooling-per-second", d.idleCoolingPerTick() * 20, 0, 100_000, warnings) / 20.0,
                bool(p, "generator-overheating-normal-tier", d.overheatLegacy(), warnings),
                bool(p, "generator-overheating-netherite-tier", d.overheatNetherite(), warnings),
                integer(p, "smart-spawner-cycle-ticks", d.smartSpawnerCycleTicks(), 1, 1_000_000, warnings),
                integer(p, "smart-spawner-min-kills", d.smartSpawnerMinKills(), 1, 100_000, warnings),
                integer(p, "smart-spawner-max-kills", d.smartSpawnerMaxKills(), 1, 100_000, warnings),
                integer(p, "smart-spawner-max-loot-rolls", d.smartSpawnerMaxLootRolls(), 1, 1024, warnings),
                integer(p, "smart-spawner-max-stack", d.smartSpawnerMaxStack(), 1, 1_000_000, warnings),
                integer(p, "smart-spawner-storage-pages", d.smartSpawnerStoragePages(), 1, 32, warnings),
                integer(p, "smart-spawner-max-experience", d.smartSpawnerMaxExperience(), 1, Integer.MAX_VALUE, warnings),
                bool(p, "smart-spawner-simulate-player-kill", d.smartSpawnerSimulatePlayerKill(), warnings),
                integer(p, "smart-spawner-looting-level", d.smartSpawnerLootingLevel(), 0, 10, warnings),
                bool(p, "smart-spawner-allow-automation-extract", d.smartSpawnerAllowAutomationExtract(), warnings),
                choice(p, "smart-spawner-drop-contents-mode", d.smartSpawnerDropContentsMode(), Set.of("KEEP_IN_ITEM", "SPILL"), warnings),
                idSet(p, "smart-spawner-mob-blacklist", d.smartSpawnerMobBlacklist(), warnings)
        );
    }

    private static void appendMissing(Path file, Map<String, String> defaults) throws IOException {
        if (Files.notExists(file)) {
            StringBuilder text = new StringBuilder("# NexGens 0.0.3 machine settings. All values are server-side.\n");
            defaults.forEach((k, v) -> text.append("# ").append(description(k)).append('\n').append(k).append('=').append(v).append('\n'));
            Files.writeString(file, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            return;
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        Set<String> present = lines.stream().map(String::trim)
                .filter(s -> !s.isEmpty() && !s.startsWith("#") && !s.startsWith("!"))
                .map(s -> { int i=s.indexOf('='); return i < 0 ? "" : s.substring(0,i).trim(); })
                .collect(Collectors.toSet());
        StringBuilder extra = new StringBuilder();
        defaults.forEach((k,v) -> { if (!present.contains(k)) extra.append("\n# ").append(description(k)).append('\n').append(k).append('=').append(v).append('\n'); });
        if (!extra.isEmpty()) Files.writeString(file, extra.toString(), StandardCharsets.UTF_8, StandardOpenOption.APPEND);
    }

    private static String description(String key) {
        return switch (key) {
            case "power-required" -> "Require linked Auto Cobble Nether Gens to receive Power Core energy.";
            case "power-per-cycle" -> "Power units consumed by one generator production cycle.";
            case "power-multiplier" -> "Multiply furnace fuel burn ticks by this value to create power units.";
            case "power-link-max-distance" -> "Maximum block distance between a Power Core and linked generator.";
            case "power-link-max-generators" -> "Maximum number of generators linked to one Power Core.";
            case "generator-max-durability" -> "Maximum durability for regular Auto Generators.";
            case "generator-repair-item" -> "Item identifier consumed to fully repair a damaged generator.";
            case "generator-heat-per-cycle" -> "Heat added after each successful generator production cycle.";
            case "generator-max-heat" -> "Heat threshold that starts an overheat cooldown.";
            case "generator-overheat-seconds" -> "How many seconds an overheated generator remains paused.";
            case "generator-idle-cooling-per-second" -> "Heat removed per second while the generator is idle.";
            case "generator-overheating-normal-tier" -> "Enable overheating for the regular generator tier.";
            case "generator-overheating-netherite-tier" -> "Enable overheating for the Netherite generator tier.";
            case "smart-spawner-cycle-ticks" -> "Ticks between Smart Spawner virtual-kill cycles.";
            case "smart-spawner-min-kills" -> "Minimum virtual kills per spawner in one cycle.";
            case "smart-spawner-max-kills" -> "Maximum virtual kills per spawner in one cycle.";
            case "smart-spawner-max-loot-rolls" -> "Maximum loot-table rolls per cycle before scaling results.";
            case "smart-spawner-max-stack" -> "Maximum number of stacked Smart Spawners in one block.";
            case "smart-spawner-storage-pages" -> "Number of 45-slot storage pages per Smart Spawner.";
            case "smart-spawner-max-experience" -> "Maximum experience points stored by one Smart Spawner block.";
            case "smart-spawner-simulate-player-kill" -> "Include player-kill loot conditions when rolling mob loot.";
            case "smart-spawner-looting-level" -> "Looting level used for Smart Spawner loot rolls.";
            case "smart-spawner-allow-automation-extract" -> "Allow hoppers and pipes to extract Smart Spawner storage.";
            case "smart-spawner-drop-contents-mode" -> "KEEP_IN_ITEM preserves contents in the dropped item; SPILL drops contents.";
            case "smart-spawner-mob-blacklist" -> "Comma-separated mob IDs that Smart Spawners cannot simulate.";
            default -> "NexGens machine setting.";
        };
    }

    private static boolean bool(Properties p, String k, boolean d, Consumer<String> w) {
        String v=p.getProperty(k); if(v==null)return d; if(v.trim().equalsIgnoreCase("true"))return true; if(v.trim().equalsIgnoreCase("false"))return false; w.accept("Invalid boolean '"+k+"'. Using "+d+"."); return d;
    }
    private static int integer(Properties p,String k,int d,int min,int max,Consumer<String>w){String v=p.getProperty(k);if(v==null)return d;try{int n=Integer.parseInt(v.trim());if(n<min||n>max)throw new NumberFormatException();return n;}catch(NumberFormatException e){w.accept("Invalid integer '"+k+"'. Using "+d+".");return d;}}
    private static double decimal(Properties p,String k,double d,double min,double max,Consumer<String>w){String v=p.getProperty(k);if(v==null)return d;try{double n=Double.parseDouble(v.trim());if(!Double.isFinite(n)||n<min||n>max)throw new NumberFormatException();return n;}catch(NumberFormatException e){w.accept("Invalid number '"+k+"'. Using "+d+".");return d;}}
    private static String id(Properties p,String k,String d,Consumer<String>w){String v=p.getProperty(k);if(v==null)return d;v=v.trim();if(!v.matches("[a-z0-9_.-]+:[a-z0-9/._-]+")){w.accept("Invalid item ID '"+k+"'. Using "+d+".");return d;}return v;}
    private static String choice(Properties p,String k,String d,Set<String> allowed,Consumer<String>w){String v=p.getProperty(k);if(v==null)return d;v=v.trim().toUpperCase(Locale.ROOT);if(!allowed.contains(v)){w.accept("Invalid value '"+k+"'. Using "+d+".");return d;}return v;}
    private static Set<String> idSet(Properties p,String k,Set<String>d,Consumer<String>w){String v=p.getProperty(k);if(v==null)return d;Set<String> set=java.util.Arrays.stream(v.split(",")).map(String::trim).filter(s->s.matches("[a-z0-9_.-]+:[a-z0-9/._-]+" )).collect(Collectors.toUnmodifiableSet());if(set.isEmpty()){w.accept("Invalid mob blacklist '"+k+"'. Using defaults.");return d;}return set;}

    private static Map<String,String> defaults(){
        Map<String,String> m=new LinkedHashMap<>();
        m.put("power-required","true");m.put("power-per-cycle","20");m.put("power-multiplier","1");m.put("power-link-max-distance","32");m.put("power-link-max-generators","8");
        m.put("generator-max-durability","10000");m.put("generator-repair-item","nexgens:auto_cobble_nether_gens");m.put("generator-heat-per-cycle","1.0");m.put("generator-max-heat","100.0");m.put("generator-overheat-seconds","10");m.put("generator-idle-cooling-per-second","2.0");m.put("generator-overheating-normal-tier","true");m.put("generator-overheating-netherite-tier","true");
        m.put("smart-spawner-cycle-ticks","400");m.put("smart-spawner-min-kills","1");m.put("smart-spawner-max-kills","4");m.put("smart-spawner-max-loot-rolls","64");m.put("smart-spawner-max-stack","1000");m.put("smart-spawner-storage-pages","2");m.put("smart-spawner-max-experience","100000");m.put("smart-spawner-simulate-player-kill","true");m.put("smart-spawner-looting-level","0");m.put("smart-spawner-allow-automation-extract","true");m.put("smart-spawner-drop-contents-mode","KEEP_IN_ITEM");m.put("smart-spawner-mob-blacklist","minecraft:ender_dragon,minecraft:wither,minecraft:warden,minecraft:player");
        return Map.copyOf(m);
    }
}
