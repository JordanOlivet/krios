package io.lakio.krios.storage.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FilterTest {

    /** An item of the tests: a kind and a wear, as a tool has. */
    record Thing(String kind, int wear) {
    }

    static final ItemTraits<Thing> TRAITS = new ItemTraits<>() {
        @Override
        public boolean sameKind(Thing first, Thing second) {
            return first.kind().equals(second.kind());
        }

        @Override
        public boolean identical(Thing first, Thing second) {
            return first.equals(second);
        }
    };

    private static final Thing NEW_SHOVEL = new Thing("shovel", 0);
    private static final Thing WORN_SHOVEL = new Thing("shovel", 40);
    private static final Thing COAL = new Thing("coal", 0);

    @Test
    void anEmptyFilterNamesNothing() {
        Filter<Thing> filter = new Filter<>(9);
        assertTrue(filter.isEmpty());
        assertFalse(filter.names(COAL, TRAITS));
    }

    @Test
    void aLineOfAKindNamesEveryItemOfThatKind() {
        Filter<Thing> filter = new Filter<>(9);
        filter.setModel(3, NEW_SHOVEL);
        assertFalse(filter.isEmpty());
        assertTrue(filter.names(NEW_SHOVEL, TRAITS));
        assertTrue(filter.names(WORN_SHOVEL, TRAITS), "whatever its wear");
        assertFalse(filter.names(COAL, TRAITS));
    }

    @Test
    void anIdenticalLineNamesOnlyWhatMatchesItsModel() {
        Filter<Thing> filter = new Filter<>(9);
        filter.setModel(0, NEW_SHOVEL);
        filter.toggleMode(0);
        assertEquals(FilterMode.IDENTICAL, filter.mode(0));
        assertTrue(filter.names(NEW_SHOVEL, TRAITS));
        assertFalse(filter.names(WORN_SHOVEL, TRAITS), "a worn shovel is not the model");
        filter.toggleMode(0);
        assertTrue(filter.names(WORN_SHOVEL, TRAITS), "back to every shovel");
    }

    @Test
    void eachLineKeepsItsOwnMode() {
        Filter<Thing> filter = new Filter<>(9);
        filter.setModel(0, NEW_SHOVEL);
        filter.setMode(0, FilterMode.IDENTICAL);
        filter.setModel(1, COAL);
        assertEquals(FilterMode.KIND, filter.mode(1));
        assertFalse(filter.names(WORN_SHOVEL, TRAITS));
        assertTrue(filter.names(COAL, TRAITS));
    }

    @Test
    void emptyingALineKeepsItsModeAndEmptiesTheFilter() {
        Filter<Thing> filter = new Filter<>(9);
        filter.setModel(8, COAL);
        filter.setMode(8, FilterMode.IDENTICAL);
        filter.setModel(8, null);
        assertNull(filter.model(8));
        assertEquals(FilterMode.IDENTICAL, filter.mode(8));
        assertTrue(filter.isEmpty());
        assertFalse(filter.names(COAL, TRAITS));
    }
}
