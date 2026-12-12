package io.lakio.krios.storage.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import io.lakio.krios.storage.logic.StorageOrder.Rank;
import org.junit.jupiter.api.Test;

class StorageOrderTest {

    private static final Rank DEDICATED = new Rank(true, 0, false);
    private static final Rank HIGH_PRIORITY = new Rank(false, 5, false);
    private static final Rank HOLDS_SOME = new Rank(false, 0, true);
    private static final Rank CATCH_ALL = new Rank(false, 0, false);

    private static List<Rank> sorted(java.util.Comparator<Rank> order) {
        List<Rank> ranks = new ArrayList<>(List.of(CATCH_ALL, HOLDS_SOME, HIGH_PRIORITY, DEDICATED));
        ranks.sort(order);
        return ranks;
    }

    @Test
    void storingTriesTheDedicatedThenThePriorityThenWhereItAlreadyIs() {
        assertEquals(List.of(DEDICATED, HIGH_PRIORITY, HOLDS_SOME, CATCH_ALL), sorted(StorageOrder.STORING));
    }

    @Test
    void drawingIsTheReverse() {
        assertEquals(List.of(CATCH_ALL, HOLDS_SOME, HIGH_PRIORITY, DEDICATED), sorted(StorageOrder.DRAWING));
    }

    @Test
    void aFilterThatNamesTheItemBeatsAnyPriority() {
        Rank dedicatedLow = new Rank(true, -50, false);
        Rank catchAllHigh = new Rank(false, 99, true);
        assertTrue(StorageOrder.STORING.compare(dedicatedLow, catchAllHigh) < 0);
    }

    @Test
    void amongDedicatedStoragesThePriorityDecides() {
        Rank first = new Rank(true, 3, false);
        Rank second = new Rank(true, 1, true);
        assertTrue(StorageOrder.STORING.compare(first, second) < 0, "priority before what it already holds");
    }

    @Test
    void aStorageTakesAnItemWithNoFilterOrWhenItsFilterNamesIt() {
        assertTrue(StorageOrder.accepts(true, false), "no filter: the catch-all");
        assertTrue(StorageOrder.accepts(false, true));
        assertFalse(StorageOrder.accepts(false, false), "a filter that does not name it");
    }
}
