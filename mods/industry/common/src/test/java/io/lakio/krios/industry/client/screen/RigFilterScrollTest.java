package io.lakio.krios.industry.client.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RigFilterScrollTest {

    /** Rows that overflow the view: 60 rows of 11 pixels, 4 of padding, 142 shown. */
    private static final int LONG = 60;

    @Test
    void aLongListScrollsToItsEnd() {
        assertEquals(60 * RigFilterScroll.ROW_H + 4 - RigFilterScroll.VIEW_H, RigFilterScroll.maxScroll(LONG));
        assertFalse(RigFilterScroll.atEnd(0, LONG));
        assertFalse(RigFilterScroll.atEnd(RigFilterScroll.maxScroll(LONG) - 1, LONG));
        assertTrue(RigFilterScroll.atEnd(RigFilterScroll.maxScroll(LONG), LONG));
    }

    @Test
    void aListThatFitsIsNeverAtAnEnd() {
        // Nothing to scroll: "at its end" would also hold before any scroll, and prove nothing.
        assertEquals(0, RigFilterScroll.maxScroll(3));
        assertFalse(RigFilterScroll.atEnd(0, 3));
    }

    @Test
    void theThumbFollowsTheScroll() {
        int travel = RigFilterScroll.VIEW_H - RigFilterScroll.thumbHeight(LONG);
        assertEquals(0, RigFilterScroll.thumbOffset(0, LONG));
        assertEquals(travel, RigFilterScroll.thumbOffset(RigFilterScroll.maxScroll(LONG), LONG));
        assertEquals(RigFilterScroll.maxScroll(LONG), RigFilterScroll.scrollForThumb(0, LONG, travel + 50));
        assertEquals(0, RigFilterScroll.scrollForThumb(100, LONG, -20));
        assertEquals(7, RigFilterScroll.scrollForThumb(7, 3, 30), "a list that fits keeps its scroll");
    }
}
