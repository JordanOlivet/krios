package io.lakio.krios.storage.logic;

/** How a filter line reads its model (the design's two modes, switched on the line). */
public enum FilterMode {
    /** Every item of the model's kind: every diamond pickaxe, whatever its wear. */
    KIND,
    /** Only what is identical to the model: an iron shovel as new. */
    IDENTICAL
}
