package io.lakio.krios.industry.machine;

import io.lakio.krios.core.network.FaceConfig;
import io.lakio.krios.core.network.Flow;
import net.minecraft.core.Direction;

/**
 * The slots a machine with inputs and outputs shows through each of its
 * faces, for hoppers, pipes and the machines it touches: the inputs on the
 * top and the sides, the outputs on the bottom, as a furnace does, within
 * what the face configuration allows.
 */
public final class FaceSlots {

    private static final int[] NONE = {};

    private final FaceConfig faces;
    private final int[] inputs;
    private final int[] outputs;

    public FaceSlots(FaceConfig faces, int[] inputs, int[] outputs) {
        this.faces = faces;
        this.inputs = inputs;
        this.outputs = outputs;
    }

    /** True when items may go in, or out, through a face: always, until the player sets it by hand. */
    public boolean allows(Direction face, boolean out) {
        return !faces.isManual(face) || faces.allows(face, Flow.ITEM, out);
    }

    public int[] through(Direction face) {
        if (face == Direction.DOWN) {
            return allows(face, true) ? outputs : NONE;
        }
        return allows(face, false) ? inputs : NONE;
    }
}
