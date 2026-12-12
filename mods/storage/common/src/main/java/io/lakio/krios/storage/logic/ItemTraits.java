package io.lakio.krios.storage.logic;

/**
 * What the transport rules need to know of an item, so they are written
 * and tested with no game: in the game an item is an ItemStack, in a unit
 * test a plain value.
 */
public interface ItemTraits<S> {

    /** The same kind of item, whatever its wear, its name or its other data. */
    boolean sameKind(S first, S second);

    /** The same kind and the same data: what stacks together. */
    boolean identical(S first, S second);
}
