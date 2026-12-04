package io.lakio.krios.industry.client.screen;

/**
 * The Rig filter's list scrolling, in GUI pixels: how far the list goes and where its
 * scrollbar's thumb sits. Plain arithmetic, apart from the window, so it is tested alone.
 */
final class RigFilterScroll {

    /** The list's visible height. */
    static final int VIEW_H = 142;
    /** One row of the list. */
    static final int ROW_H = 11;
    /** The list's padding, top and bottom together. */
    private static final int PADDING = 4;
    private static final int MIN_THUMB = 12;

    private RigFilterScroll() {
    }

    static int maxScroll(int rowCount) {
        return Math.max(0, rowCount * ROW_H + PADDING - VIEW_H);
    }

    static int thumbHeight(int rowCount) {
        return Math.max(MIN_THUMB, VIEW_H * VIEW_H / (rowCount * ROW_H + PADDING));
    }

    /** Scrolled to the list's end; false for a list that fits, which has no end to reach. */
    static boolean atEnd(int scroll, int rowCount) {
        return scroll > 0 && scroll == maxScroll(rowCount);
    }

    /** The thumb's top below the list's top. */
    static int thumbOffset(int scroll, int rowCount) {
        int max = maxScroll(rowCount);
        return max == 0 ? 0 : (VIEW_H - thumbHeight(rowCount)) * scroll / max;
    }

    /** The scroll that puts the thumb's top {@code offset} below the list's top, as far as the list goes. */
    static int scrollForThumb(int scroll, int rowCount, double offset) {
        int travel = VIEW_H - thumbHeight(rowCount);
        if (travel <= 0) {
            return scroll;
        }
        return (int) Math.round(Math.max(0, Math.min(1, offset / travel)) * maxScroll(rowCount));
    }
}
