package io.lakio.krios.core.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import io.lakio.krios.core.Constants;
import io.lakio.krios.core.client.hud.HudPlacement;

/**
 * Tiny client-side preferences (purely cosmetic state, never gameplay).
 * Stored in the loader-agnostic config/ folder of the game directory; every
 * read and write is failure-tolerant — worst case the preference resets.
 */
public final class ClientPrefs {

    private static final Path FILE = Path.of("config", "krios_core-client.properties");
    private static final String STATS_EXPANDED = "stats_panel_expanded";
    private static final String FACES_OPEN = "faces_panel_open";
    private static final String MODULE_BAY_OPEN = "module_bay_open";
    private static final String CENSUS_OPEN = "census_panel_open";
    private static final String BOOT_ANIMATION = "boot_animation";
    private static final String CALIBRATOR_HINT_SHOWN = "calibrator_hint_shown";
    private static final String CALIBRATOR_HINT_PLACE = "calibrator_hint_place";

    private static Properties props;
    /** Read every frame the hint is drawn: parsed once, then kept. */
    private static HudPlacement calibratorHintPlacement;

    private ClientPrefs() {
    }

    /** The Calibrator's hint on screen (ADR-043): the player may hide it. */
    public static boolean calibratorHintShown() {
        return Boolean.parseBoolean(load().getProperty(CALIBRATOR_HINT_SHOWN, "true"));
    }

    public static void setCalibratorHintShown(boolean shown) {
        load().setProperty(CALIBRATOR_HINT_SHOWN, Boolean.toString(shown));
        save();
    }

    /** Where the player put the Calibrator's hint; the default corner until they move it. */
    public static HudPlacement calibratorHintPlacement() {
        if (calibratorHintPlacement == null) {
            String saved = load().getProperty(CALIBRATOR_HINT_PLACE);
            HudPlacement parsed = saved == null ? HudPlacement.DEFAULT : HudPlacement.parse(saved);
            if (parsed == null) {
                Constants.LOG.warn("{}: '{}' is no place for {} (a corner and two gaps, as in '{}'); "
                        + "the hint goes back to its default corner",
                        FILE, saved, CALIBRATOR_HINT_PLACE, HudPlacement.DEFAULT.serialize());
                parsed = HudPlacement.DEFAULT;
            }
            calibratorHintPlacement = parsed;
        }
        return calibratorHintPlacement;
    }

    public static void setCalibratorHintPlacement(HudPlacement placement) {
        calibratorHintPlacement = placement;
        load().setProperty(CALIBRATOR_HINT_PLACE, placement.serialize());
        save();
    }

    public static boolean statsExpanded() {
        return Boolean.parseBoolean(load().getProperty(STATS_EXPANDED, "true"));
    }

    public static void setStatsExpanded(boolean expanded) {
        load().setProperty(STATS_EXPANDED, Boolean.toString(expanded));
        save();
    }

    public static boolean facesOpen() {
        return Boolean.parseBoolean(load().getProperty(FACES_OPEN, "false"));
    }

    public static void setFacesOpen(boolean open) {
        load().setProperty(FACES_OPEN, Boolean.toString(open));
        save();
    }

    public static boolean moduleBayOpen() {
        return Boolean.parseBoolean(load().getProperty(MODULE_BAY_OPEN, "true"));
    }

    public static void setModuleBayOpen(boolean open) {
        load().setProperty(MODULE_BAY_OPEN, Boolean.toString(open));
        save();
    }

    public static boolean censusOpen() {
        return Boolean.parseBoolean(load().getProperty(CENSUS_OPEN, "true"));
    }

    public static void setCensusOpen(boolean open) {
        load().setProperty(CENSUS_OPEN, Boolean.toString(open));
        save();
    }

    /** Terminal boot flicker on screen open; set false in the file to skip. */
    public static boolean bootAnimation() {
        return Boolean.parseBoolean(load().getProperty(BOOT_ANIMATION, "true"));
    }

    private static Properties load() {
        if (props == null) {
            props = new Properties();
            if (Files.exists(FILE)) {
                try (InputStream in = Files.newInputStream(FILE)) {
                    props.load(in);
                } catch (IOException e) {
                    Constants.LOG.warn("Could not read {}: every client preference takes its default", FILE, e);
                }
            }
        }
        return props;
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) {
                props.store(out, "Krios client preferences");
            }
        } catch (IOException e) {
            Constants.LOG.warn("Could not write {}: the change lasts until the game closes", FILE, e);
        }
    }
}
