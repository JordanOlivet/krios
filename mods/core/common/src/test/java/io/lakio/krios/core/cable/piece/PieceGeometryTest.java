package io.lakio.krios.core.cable.piece;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class PieceGeometryTest {

    private static final double PIXEL = 1.0 / 16.0;

    @Test
    void aHitOnTheCoreTakesTheFaceClicked() {
        // The core's north face, at z = 6 pixels: the hit lies on its boundary.
        assertEquals(Direction.NORTH, PieceGeometry.faceAt(0.5, 0.5, 6 * PIXEL, Direction.NORTH));
        // The core's top, near a corner.
        assertEquals(Direction.UP, PieceGeometry.faceAt(9.9 * PIXEL, 10 * PIXEL, 6.1 * PIXEL, Direction.UP));
        // The core's edge between top and east: both axes reach as far, the face clicked decides.
        assertEquals(Direction.UP, PieceGeometry.faceAt(10 * PIXEL, 10 * PIXEL, 0.5, Direction.UP));
        assertEquals(Direction.EAST, PieceGeometry.faceAt(10 * PIXEL, 10 * PIXEL, 0.5, Direction.EAST));
    }

    @Test
    void aHitOnAnArmNamesTheArmsFaceWhicheverSideIsHit() {
        // The top side of the east arm.
        assertEquals(Direction.EAST, PieceGeometry.faceAt(13 * PIXEL, 10 * PIXEL, 0.5, Direction.UP));
        // The west side of the down arm.
        assertEquals(Direction.DOWN, PieceGeometry.faceAt(6 * PIXEL, 3 * PIXEL, 0.5, Direction.WEST));
    }

    @Test
    void aHitOnAPlateNamesThePlatesFaceEvenAtItsCorner() {
        // The north plate spans 3 to 13 pixels on x and y, 0 to 2 on z.
        assertEquals(Direction.NORTH, PieceGeometry.faceAt(13 * PIXEL, 3 * PIXEL, 2 * PIXEL, Direction.SOUTH));
        assertEquals(Direction.NORTH, PieceGeometry.faceAt(3 * PIXEL, 13 * PIXEL, 0, Direction.NORTH));
        // The up plate's edge, hit from the side.
        assertEquals(Direction.UP, PieceGeometry.faceAt(13 * PIXEL, 15 * PIXEL, 3 * PIXEL, Direction.EAST));
    }
}
