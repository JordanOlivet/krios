package io.lakio.krios.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import io.lakio.krios.core.Constants;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

/**
 * Per-world server balance config (ADR-015): the ADR-007 difficulty
 * multipliers, stored in {@code <world>/serverconfig/krios_core-server.properties}
 * and editable on disk or live through {@code /krios_core config}. The file speaks
 * human decimals ("1.5"); game logic reads permille ints and stays
 * allocation-free (ADR-012 discipline).
 *
 * Server-thread only. The cache follows the current server instance, so
 * switching singleplayer worlds reloads the right file; without a server
 * (client-side call, unreadable file) every key answers its default. The file
 * is written on first load, so it materializes as soon as a world uses any
 * configurable value.
 *
 * <p>Beside the multipliers, a Krios mod declares its own settings at
 * startup, before any world loads: a whole number in a range
 * ({@link #registerInt}) or a list of names ({@link #registerList}, comma
 * separated in the file). They live in the same file and the same command.
 */
public final class KriosConfig {

    public enum Key {
        /** Multiplies every machine's per-operation energy cost. */
        ENERGY_COST("energy_cost", 10_000),
        /** Multiplies the base data XP of operations reported to KOIOS. */
        XP_RATE("xp_rate", 10_000),
        /**
         * The E a Flux Resonator makes from one unit of another mod's energy,
         * FE or TRE (ADR-056). One at most: Krios energy leaves one for one,
         * so a rate above one would multiply it through another mod's cable.
         */
        ENERGY_CONVERSION("energy_conversion", 1000);

        private final String id;
        private final int maxPermille;

        Key(String id, int maxPermille) {
            this.id = id;
            this.maxPermille = maxPermille;
        }

        public String id() {
            return id;
        }

        /** The most this key takes, in thousandths. */
        public int maxPermille() {
            return maxPermille;
        }
    }

    public static final double MIN_VALUE = 0.0;
    public static final double MAX_VALUE = 10.0;
    public static final int DEFAULT_PERMILLE = 1000;

    private static final String FILE_NAME = "krios_core-server.properties";
    private static final Key[] KEYS = Key.values();

    // Cache keyed on server identity: a new singleplayer world means a new
    // MinecraftServer, so a mismatch (or a collected reference) reloads.
    private static WeakReference<MinecraftServer> owner = new WeakReference<>(null);
    private static final int[] values = defaults();

    /** A whole-number setting a mod declared; its value lives in {@link #intValues}. */
    public record IntSetting(String id, int defaultValue, int min, int max, int index) {
    }

    /** A list-of-names setting a mod declared; its value lives in {@link #listValues}. */
    public record ListSetting(String id, int index) {
    }

    private static final List<IntSetting> INT_SETTINGS = new ArrayList<>();
    private static final List<ListSetting> LIST_SETTINGS = new ArrayList<>();
    private static final List<Integer> intValues = new ArrayList<>();
    private static final List<List<String>> listValues = new ArrayList<>();

    /** Declares a whole-number setting (at mod init). Its id must not be taken. */
    public static synchronized IntSetting registerInt(String id, int defaultValue, int min, int max) {
        checkFree(id);
        IntSetting setting = new IntSetting(id, defaultValue, min, max, INT_SETTINGS.size());
        INT_SETTINGS.add(setting);
        intValues.add(defaultValue);
        owner = new WeakReference<>(null);
        return setting;
    }

    /** Declares a list-of-names setting, empty by default (at mod init). Its id must not be taken. */
    public static synchronized ListSetting registerList(String id) {
        checkFree(id);
        ListSetting setting = new ListSetting(id, LIST_SETTINGS.size());
        LIST_SETTINGS.add(setting);
        listValues.add(List.of());
        owner = new WeakReference<>(null);
        return setting;
    }

    private static void checkFree(String id) {
        for (Key key : KEYS) {
            if (key.id().equals(id)) {
                throw new IllegalArgumentException("config id taken: " + id);
            }
        }
        if (INT_SETTINGS.stream().anyMatch(s -> s.id().equals(id))
                || LIST_SETTINGS.stream().anyMatch(s -> s.id().equals(id))) {
            throw new IllegalArgumentException("config id taken: " + id);
        }
    }

    public static List<IntSetting> intSettings() {
        return List.copyOf(INT_SETTINGS);
    }

    public static List<ListSetting> listSettings() {
        return List.copyOf(LIST_SETTINGS);
    }

    /** A whole-number setting's value; its default without a server. */
    public static int get(@Nullable MinecraftServer server, IntSetting setting) {
        if (server == null) {
            return setting.defaultValue();
        }
        if (owner.get() != server) {
            load(server);
        }
        return intValues.get(setting.index());
    }

    /** A list setting's names (immutable); empty without a server. */
    public static List<String> get(@Nullable MinecraftServer server, ListSetting setting) {
        if (server == null) {
            return List.of();
        }
        if (owner.get() != server) {
            load(server);
        }
        return listValues.get(setting.index());
    }

    /** Sets (clamped), applies live and persists a whole-number setting. */
    public static void set(MinecraftServer server, IntSetting setting, int value) {
        get(server, setting);
        intValues.set(setting.index(), Math.max(setting.min(), Math.min(setting.max(), value)));
        save(server);
    }

    /** Sets, applies live and persists a list setting (names trimmed, blanks dropped). */
    public static void set(MinecraftServer server, ListSetting setting, List<String> names) {
        get(server, setting);
        listValues.set(setting.index(), cleanList(names));
        save(server);
    }

    /** The names of a comma-separated list, trimmed, lower case, blanks and repeats dropped. */
    public static List<String> parseList(String raw) {
        return cleanList(Arrays.asList(raw.split(",")));
    }

    private static List<String> cleanList(List<String> names) {
        List<String> out = new ArrayList<>();
        for (String name : names) {
            String clean = name.trim().toLowerCase(java.util.Locale.ROOT);
            if (!clean.isEmpty() && !out.contains(clean)) {
                out.add(clean);
            }
        }
        return List.copyOf(out);
    }

    private KriosConfig() {
    }

    /** Multiplier for one key, permille. Defaults without a server. */
    public static int permille(@Nullable MinecraftServer server, Key key) {
        if (server == null) {
            return DEFAULT_PERMILLE;
        }
        if (owner.get() != server) {
            load(server);
        }
        return values[key.ordinal()];
    }

    /** Human-readable multiplier for command feedback. */
    public static double value(@Nullable MinecraftServer server, Key key) {
        return permille(server, key) / 1000.0;
    }

    /** Sets, clamps, applies live and persists one key. */
    public static void set(MinecraftServer server, Key key, double value) {
        permille(server, key);
        values[key.ordinal()] = clamp(key, (int) Math.round(value * 1000.0));
        save(server);
    }

    /** Integer difficulty scaling: {@code base * permille / 1000}. */
    public static int scale(int base, int permille) {
        return (int) ((long) base * permille / 1000L);
    }

    private static void load(MinecraftServer server) {
        System.arraycopy(defaults(), 0, values, 0, values.length);
        for (IntSetting setting : INT_SETTINGS) {
            intValues.set(setting.index(), setting.defaultValue());
        }
        for (ListSetting setting : LIST_SETTINGS) {
            listValues.set(setting.index(), List.of());
        }
        Path file = file(server);
        boolean present = Files.exists(file);
        boolean complete = true;
        boolean readable = true;
        if (present) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            } catch (IOException e) {
                readable = false;
                Constants.LOG.warn("Could not read {}: the settings not read take their default, and the file is not rewritten", file, e);
            }
            complete = holdsEverySetting(props);
            for (Key key : KEYS) {
                String raw = props.getProperty(key.id());
                if (raw != null) {
                    try {
                        values[key.ordinal()] = clamp(key,
                                (int) Math.round(Double.parseDouble(raw.trim()) * 1000.0));
                    } catch (NumberFormatException e) {
                        Constants.LOG.warn("{}: {} is not a number ('{}'), its default is kept", file, key.id(), raw);
                    }
                }
            }
            for (IntSetting setting : INT_SETTINGS) {
                String raw = props.getProperty(setting.id());
                if (raw == null) {
                    continue;
                }
                try {
                    intValues.set(setting.index(),
                            Math.max(setting.min(), Math.min(setting.max(), Integer.parseInt(raw.trim()))));
                } catch (NumberFormatException e) {
                    Constants.LOG.warn("{}: {} is not a whole number ('{}'), its default is kept", file, setting.id(), raw);
                }
            }
            for (ListSetting setting : LIST_SETTINGS) {
                String raw = props.getProperty(setting.id());
                if (raw == null) {
                    continue;
                }
                listValues.set(setting.index(), parseList(raw));
            }
        }
        owner = new WeakReference<>(server);
        // A missing file, or one written before a setting existed, gets them. An
        // unreadable one is not replaced by the defaults: its settings would be lost.
        if (readable && (!present || !complete)) {
            save(server);
        }
    }

    /** False for a file written before one of today's settings existed: it is written again, with every setting. */
    static boolean holdsEverySetting(Properties props) {
        for (Key key : KEYS) {
            if (props.getProperty(key.id()) == null) {
                return false;
            }
        }
        for (IntSetting setting : INT_SETTINGS) {
            if (props.getProperty(setting.id()) == null) {
                return false;
            }
        }
        for (ListSetting setting : LIST_SETTINGS) {
            if (props.getProperty(setting.id()) == null) {
                return false;
            }
        }
        return true;
    }

    private static void save(MinecraftServer server) {
        Properties props = new Properties();
        for (Key key : KEYS) {
            props.setProperty(key.id(), Double.toString(values[key.ordinal()] / 1000.0));
        }
        for (IntSetting setting : INT_SETTINGS) {
            props.setProperty(setting.id(), Integer.toString(intValues.get(setting.index())));
        }
        for (ListSetting setting : LIST_SETTINGS) {
            props.setProperty(setting.id(), String.join(",", listValues.get(setting.index())));
        }
        Path file = file(server);
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "Krios server config: multipliers (" + MIN_VALUE + "-" + MAX_VALUE
                        + "), energy_conversion (" + MIN_VALUE + "-1.0), 1.0 = default, and the mods' settings "
                        + "(lists comma separated); editable in game with /krios_core config");
            }
        } catch (IOException e) {
            Constants.LOG.warn("Could not write {}: the settings last until the server stops", file, e);
        }
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(FILE_NAME);
    }

    /** A key's value within its range: from zero to the key's own most. */
    static int clamp(Key key, int permille) {
        return Math.max((int) (MIN_VALUE * 1000), Math.min(key.maxPermille(), permille));
    }

    private static int[] defaults() {
        int[] defaults = new int[KEYS.length];
        Arrays.fill(defaults, DEFAULT_PERMILLE);
        return defaults;
    }
}
