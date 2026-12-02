package io.lakio.krios.core.client.hud;

import java.util.Locale;

/**
 * Where the player put an element of the HUD (ADR-043): a corner of the
 * screen and the gap to it, in GUI pixels. Kept as a corner and a gap, not
 * as a point, so the element stays against its edges when the window or the
 * GUI scale changes. JDK types only: the rule is tested with no game.
 */
public record HudPlacement(Anchor anchor, int gapX, int gapY) {

    public enum Anchor {
        TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT;

        boolean right() {
            return this == TOP_RIGHT || this == BOTTOM_RIGHT;
        }

        boolean bottom() {
            return this == BOTTOM_LEFT || this == BOTTOM_RIGHT;
        }
    }

    /** The gap an element keeps to an edge it is dropped near. */
    public static final int MARGIN_PX = 4;
    /** Dropped this close to that gap, an element takes it: edges line up without a pixel hunt. */
    public static final int SNAP_PX = 6;

    public static final HudPlacement DEFAULT = new HudPlacement(Anchor.TOP_LEFT, MARGIN_PX, MARGIN_PX);

    /** The left edge of an element {@code width} wide, kept inside the screen. */
    public int left(int screenWidth, int width) {
        int x = anchor.right() ? screenWidth - width - gapX : gapX;
        return clamp(x, screenWidth - width);
    }

    /** The top edge of an element {@code height} high, kept inside the screen. */
    public int top(int screenHeight, int height) {
        int y = anchor.bottom() ? screenHeight - height - gapY : gapY;
        return clamp(y, screenHeight - height);
    }

    /**
     * The placement of an element dropped with its top left corner at
     * (x, y): pushed back inside the screen, tied to the corner its centre
     * is nearest to, and snapped to the margin when it is dropped near it.
     */
    public static HudPlacement at(int x, int y, int width, int height, int screenWidth, int screenHeight) {
        int left = clamp(x, screenWidth - width);
        int top = clamp(y, screenHeight - height);
        boolean right = left + width / 2 > screenWidth / 2;
        boolean bottom = top + height / 2 > screenHeight / 2;
        Anchor anchor = bottom
                ? (right ? Anchor.BOTTOM_RIGHT : Anchor.BOTTOM_LEFT)
                : (right ? Anchor.TOP_RIGHT : Anchor.TOP_LEFT);
        int gapX = right ? screenWidth - width - left : left;
        int gapY = bottom ? screenHeight - height - top : top;
        return new HudPlacement(anchor, snap(gapX), snap(gapY));
    }

    /** {@code top_left,4,4}: what the preferences file holds. */
    public String serialize() {
        return anchor.name().toLowerCase(Locale.ROOT) + "," + gapX + "," + gapY;
    }

    /** The placement a preferences value holds, or null when it is not one. */
    public static HudPlacement parse(String value) {
        String[] parts = value.trim().split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            Anchor anchor = Anchor.valueOf(parts[0].trim().toUpperCase(Locale.ROOT));
            int gapX = Integer.parseInt(parts[1].trim());
            int gapY = Integer.parseInt(parts[2].trim());
            return gapX < 0 || gapY < 0 ? null : new HudPlacement(anchor, gapX, gapY);
        } catch (IllegalArgumentException notAPlacement) {
            // An unknown corner or a gap that is no number: the caller says so and falls back.
            return null;
        }
    }

    private static int snap(int gap) {
        return gap <= MARGIN_PX + SNAP_PX ? MARGIN_PX : gap;
    }

    /** A screen smaller than the element keeps its top left corner in view. */
    private static int clamp(int value, int max) {
        return Math.max(0, Math.min(value, max));
    }
}
