package io.lakio.krios.industry.machine;

import java.util.stream.IntStream;

import io.lakio.krios.core.network.FaceConfig;
import io.lakio.krios.core.network.Flow;
import net.minecraft.core.Direction;

/**
 * The slots a machine with inputs and outputs shows through each of its
 * faces, for hoppers, pipes and the machines it touches. A face left alone,
 * or configured by a contact, is a furnace's: the inputs on the top and the
 * sides, the outputs on the bottom. A face set by hand is its own contract,
 * whatever its side: it shows what it lets through, in, out or both.
 */
public final class FaceSlots {

    private static final int[] NONE = {};

    private final FaceConfig faces;
    private final int[] inputs;
    private final int[] outputs;
    private final int[] both;

    public FaceSlots(FaceConfig faces, int[] inputs, int[] outputs) {
        this.faces = faces;
        this.inputs = inputs;
        this.outputs = outputs;
        both = IntStream.concat(IntStream.of(inputs), IntStream.of(outputs)).toArray();
    }

    /** True when items may go in, or out, through a face: always, until the player sets it by hand. */
    public boolean allows(Direction face, boolean out) {
        return !faces.isManual(face) || faces.allows(face, Flow.ITEM, out);
    }

    public int[] through(Direction face) {
        if (!faces.isManual(face)) {
            return face == Direction.DOWN ? outputs : inputs;
        }
        boolean in = faces.allows(face, Flow.ITEM, false);
        boolean out = faces.allows(face, Flow.ITEM, true);
        return in && out ? both : in ? inputs : out ? outputs : NONE;
    }
}
