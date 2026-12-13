package io.lakio.krios.storage.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * What the Storage Console shows of the storage: the entries a search
 * keeps, in the order the player chose. With no game, so it is tested
 * alone: an entry is anything with a name, an id and a count.
 */
public final class ConsoleQuery {

    /** The order of the grid. */
    public enum Sort {
        /** The most held first, then by name. */
        COUNT,
        /** By name, A to Z. */
        NAME;

        public Sort next() {
            return this == COUNT ? NAME : COUNT;
        }
    }

    private ConsoleQuery() {
    }

    /**
     * The entries whose name or id holds every word of {@code search}, in
     * any case and order, sorted. An empty search keeps them all.
     */
    public static <T> List<T> view(List<T> entries, String search, Sort sort, Function<T, String> name,
            Function<T, String> id, ToIntFunction<T> count) {
        String[] words = search.trim().toLowerCase(Locale.ROOT).split("\\s+");
        List<T> kept = new ArrayList<>();
        for (T entry : entries) {
            String text = (name.apply(entry) + " " + id.apply(entry)).toLowerCase(Locale.ROOT);
            boolean all = true;
            for (String word : words) {
                if (!word.isEmpty() && !text.contains(word)) {
                    all = false;
                    break;
                }
            }
            if (all) {
                kept.add(entry);
            }
        }
        Comparator<T> byName = Comparator.comparing(entry -> name.apply(entry).toLowerCase(Locale.ROOT));
        kept.sort(sort == Sort.COUNT
                ? Comparator.comparingInt(count).reversed().thenComparing(byName)
                : byName.thenComparing(Comparator.comparingInt(count).reversed()));
        return kept;
    }

    /**
     * A count in four characters at most, as the grid shows it under an
     * item: 999, 1.2k, 18k, 1.5M. Rounded down, so it never shows more than
     * the storage holds.
     */
    public static String compact(long count) {
        if (count < 1000) {
            return Long.toString(Math.max(0, count));
        }
        String[] units = {"k", "M", "G"};
        double value = count;
        int unit = -1;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        if (value < 10) {
            double tenths = Math.floor(value * 10) / 10;
            return (tenths == Math.floor(tenths) ? Long.toString((long) tenths) : Double.toString(tenths)) + units[unit];
        }
        return (long) Math.floor(value) + units[unit];
    }
}
