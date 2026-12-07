package io.lakio.krios.core.cable.piece;

import net.minecraft.core.Direction;

/**
 * Where a click on a conduit lands (ADR-055). The conduit's core is the
 * cube from 6 to 10 pixels; an arm, or a piece, leaves it toward one face.
 * A point beyond the core along one axis belongs to the face that axis
 * points to: a click on an arm or on a piece names that face, whichever
 * side of it was hit, so a piece can go toward a machine the conduit
 * already reaches. A point on the core takes the face clicked, which
 * decides on the core's edges, where two axes reach as far.
 */
public final class PieceGeometry {

    /** Half the core's side, in blocks (4 pixels from the centre). */
    private static final double CORE_HALF = 2.0 / 16.0;
    /** A hit on the core's own face lands on its boundary: a rounding must not move it to an arm. */
    private static final double EPSILON = 1.0E-4;

    private PieceGeometry() {
    }

    /**
     * The face a hit names, from the hit's position inside the block
     * (each coordinate from 0 to 1) and the face of the shape it hit.
     */
    public static Direction faceAt(double x, double y, double z, Direction clicked) {
        double dx = x - 0.5;
        double dy = y - 0.5;
        double dz = z - 0.5;
        double ax = Math.abs(dx);
        double ay = Math.abs(dy);
        double az = Math.abs(dz);
        double reach = Math.max(ax, Math.max(ay, az));
        if (reach <= CORE_HALF + EPSILON) {
            return clicked;
        }
        if (ax == reach) {
            return dx > 0 ? Direction.EAST : Direction.WEST;
        }
        if (ay == reach) {
            return dy > 0 ? Direction.UP : Direction.DOWN;
        }
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
