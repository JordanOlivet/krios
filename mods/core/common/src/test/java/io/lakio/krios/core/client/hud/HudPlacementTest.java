package io.lakio.krios.core.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.lakio.krios.core.client.hud.HudPlacement.Anchor;
import org.junit.jupiter.api.Test;

class HudPlacementTest {

    private static final int W = 190;
    private static final int H = 50;

    @Test
    void theDefaultSitsInTheTopLeftCorner() {
        assertEquals(4, HudPlacement.DEFAULT.left(640, W));
        assertEquals(4, HudPlacement.DEFAULT.top(360, H));
    }

    @Test
    void aDropTiesTheElementToTheNearestCorner() {
        assertEquals(new HudPlacement(Anchor.TOP_LEFT, 100, 60), HudPlacement.at(100, 60, W, H, 640, 360));
        assertEquals(new HudPlacement(Anchor.TOP_RIGHT, 50, 60), HudPlacement.at(400, 60, W, H, 640, 360));
        assertEquals(new HudPlacement(Anchor.BOTTOM_LEFT, 100, 60), HudPlacement.at(100, 250, W, H, 640, 360));
        assertEquals(new HudPlacement(Anchor.BOTTOM_RIGHT, 50, 60), HudPlacement.at(400, 250, W, H, 640, 360));
    }

    @Test
    void anElementStaysAgainstItsCornerWhenTheScreenChanges() {
        HudPlacement placement = HudPlacement.at(400, 250, W, H, 640, 360);
        assertEquals(400, placement.left(640, W));
        assertEquals(250, placement.top(360, H));
        // A wider and taller screen: the same gaps to the right and bottom edges.
        assertEquals(960 - W - 50, placement.left(960, W));
        assertEquals(540 - H - 60, placement.top(540, H));
        // A wider element (a longer line of text) grows away from that corner.
        assertEquals(640 - 230 - 50, placement.left(640, 230));
    }

    @Test
    void aDropOutsideTheScreenIsPushedBackInside() {
        HudPlacement far = HudPlacement.at(5000, 5000, W, H, 640, 360);
        assertEquals(640 - W - 4, far.left(640, W));
        assertEquals(360 - H - 4, far.top(360, H));
        HudPlacement negative = HudPlacement.at(-300, -300, W, H, 640, 360);
        assertEquals(HudPlacement.DEFAULT, negative);
    }

    @Test
    void aDropNearAnEdgeSnapsToTheMargin() {
        assertEquals(new HudPlacement(Anchor.TOP_LEFT, 4, 4), HudPlacement.at(10, 0, W, H, 640, 360));
        assertEquals(new HudPlacement(Anchor.TOP_LEFT, 11, 30), HudPlacement.at(11, 30, W, H, 640, 360));
    }

    @Test
    void aSavedPlacementNeverLeavesTheScreen() {
        // Saved on a large screen, read on a small one.
        HudPlacement saved = new HudPlacement(Anchor.TOP_LEFT, 900, 700);
        assertEquals(640 - W, saved.left(640, W));
        assertEquals(360 - H, saved.top(360, H));
        assertEquals(0, new HudPlacement(Anchor.BOTTOM_RIGHT, 900, 700).left(640, W));
        // A screen narrower than the element keeps its left edge in view.
        assertEquals(0, HudPlacement.DEFAULT.left(100, W));
    }

    @Test
    void aPlacementSurvivesThePreferencesFile() {
        HudPlacement placement = new HudPlacement(Anchor.BOTTOM_RIGHT, 12, 40);
        assertEquals("bottom_right,12,40", placement.serialize());
        assertEquals(placement, HudPlacement.parse(placement.serialize()));
        assertEquals(placement, HudPlacement.parse(" Bottom_Right , 12 , 40 "));
    }

    @Test
    void aValueThatIsNoPlacementIsRefused() {
        assertNull(HudPlacement.parse(""));
        assertNull(HudPlacement.parse("middle,4,4"));
        assertNull(HudPlacement.parse("top_left,4"));
        assertNull(HudPlacement.parse("top_left,four,4"));
        assertNull(HudPlacement.parse("top_left,-1,4"));
    }
}
