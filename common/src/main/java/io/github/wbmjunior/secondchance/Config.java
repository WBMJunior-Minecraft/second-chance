package io.github.wbmjunior.secondchance;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/** Settings from config/second-chance.properties. Missing keys keep their defaults; the file is rewritten with every key. */
public final class Config {
    public enum XpMode { VANILLA, ALL, NONE }

    public static int ownerLockSeconds = 300;
    public static XpMode xp = XpMode.VANILLA;
    public static boolean captureOtherDrops = true;
    public static boolean modSlots = true;
    public static int searchRadius = 32;
    public static boolean locatorSkull = true;

    private Config() {}

    static void load(Path file) {
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                p.load(r);
            } catch (IOException e) {
                SecondChance.LOG.warn("Could not read {}, using defaults", file, e);
            }
        }
        ownerLockSeconds = intOf(p, "ownerLockSeconds", ownerLockSeconds, 0, 86400);
        try {
            xp = XpMode.valueOf(p.getProperty("xp", xp.name()).trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            SecondChance.LOG.warn("Unknown xp mode in {}, using vanilla", file);
            xp = XpMode.VANILLA;
        }
        captureOtherDrops = boolOf(p, "captureOtherDrops", captureOtherDrops);
        modSlots = boolOf(p, "modSlots", modSlots);
        searchRadius = intOf(p, "searchRadius", searchRadius, 0, 64);
        locatorSkull = boolOf(p, "locatorSkull", locatorSkull);
        save(file);
    }

    private static void save(Path file) {
        String text = """
                # Second Chance settings. Restart the game or server after editing.

                # Seconds a grave stays locked to its owner. Other players can open it after this. Default 300 (5 minutes).
                ownerLockSeconds=%d

                # Experience kept in the grave: vanilla (what vanilla would drop), all (every point), none (vanilla orbs drop instead).
                xp=%s

                # Also keep other items that drop when you die (for example from mods) in the grave.
                captureOtherDrops=%b

                # Keep items from Curios, Trinkets Updated and Ohmega slots in the grave and put them back on claim.
                modSlots=%b

                # How far (in blocks) to look for room for the grave block. 0 to 64.
                searchRadius=%d

                # Show a skull on the locator bar pointing at your newest grave (also needs the locatorBar game rule).
                locatorSkull=%b
                """.formatted(ownerLockSeconds, xp.name().toLowerCase(Locale.ROOT), captureOtherDrops, modSlots, searchRadius, locatorSkull);
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                w.write(text);
            }
        } catch (IOException e) {
            SecondChance.LOG.warn("Could not write {}", file, e);
        }
    }

    private static int intOf(Properties p, String key, int def, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(p.getProperty(key, String.valueOf(def)).trim())));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static boolean boolOf(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }
}
