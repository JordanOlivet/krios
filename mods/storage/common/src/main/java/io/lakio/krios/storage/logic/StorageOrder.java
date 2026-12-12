package io.lakio.krios.storage.logic;

import java.util.Comparator;

/**
 * In which order the storages of a network are tried for one item
 * (ADR-051). Storing: first a storage whose filter names the item, then
 * the highest priority, then a storage that already holds the item, so
 * sorting works as soon as the dedicated chests have a filter and the
 * chest with none is the catch-all. Drawing is the reverse: the catch-all
 * and the low priorities empty first, the dedicated chests last.
 */
public final class StorageOrder {

    /** What the order reads of one storage, for one item. */
    public record Rank(boolean named, int priority, boolean holds) {
    }

    /** The order to store in: the first is tried first. */
    public static final Comparator<Rank> STORING = (first, second) -> {
        if (first.named() != second.named()) {
            return first.named() ? -1 : 1;
        }
        if (first.priority() != second.priority()) {
            return Integer.compare(second.priority(), first.priority());
        }
        return Boolean.compare(second.holds(), first.holds());
    };

    /** The order to draw from: the reverse of {@link #STORING}. */
    public static final Comparator<Rank> DRAWING = STORING.reversed();

    private StorageOrder() {
    }

    /** A storage takes an item when its filter is empty or names it. */
    public static boolean accepts(boolean filterEmpty, boolean named) {
        return filterEmpty || named;
    }
}
