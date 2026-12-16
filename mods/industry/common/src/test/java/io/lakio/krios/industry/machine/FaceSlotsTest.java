package io.lakio.krios.industry.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.lakio.krios.core.network.FaceConfig;
import io.lakio.krios.core.network.Flow;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class FaceSlotsTest {

    private static final int[] INPUTS = {0, 1};
    private static final int[] OUTPUTS = {2, 3};
    private static final short IN = FaceConfig.flowBits(Flow.ITEM, false);
    private static final short OUT = FaceConfig.flowBits(Flow.ITEM, true);

    private final FaceConfig faces = new FaceConfig();
    private final FaceSlots slots = new FaceSlots(faces, INPUTS, OUTPUTS);

    @Test
    void aFaceLeftAloneIsAFurnaces() {
        for (Direction face : Direction.values()) {
            assertArrayEquals(face == Direction.DOWN ? OUTPUTS : INPUTS, slots.through(face), face.getName());
        }
    }

    @Test
    void aFaceConfiguredByContactStaysAFurnaces() {
        faces.setAuto(Direction.WEST, Flow.ITEM, true);
        faces.setAuto(Direction.DOWN, Flow.ITEM, false);
        assertArrayEquals(INPUTS, slots.through(Direction.WEST));
        assertArrayEquals(OUTPUTS, slots.through(Direction.DOWN));
    }

    @Test
    void aFaceSetByHandShowsWhatItLetsThroughWhateverItsSide() {
        for (Direction face : Direction.values()) {
            faces.enterManual(face, IN);
            assertArrayEquals(INPUTS, slots.through(face), face.getName() + " set to let items in");
            assertTrue(slots.allows(face, false) && !slots.allows(face, true));
            faces.enterManual(face, OUT);
            assertArrayEquals(OUTPUTS, slots.through(face), face.getName() + " set to let items out");
            assertTrue(slots.allows(face, true) && !slots.allows(face, false));
            faces.enterManual(face, (short) (IN | OUT));
            assertArrayEquals(new int[] {0, 1, 2, 3}, slots.through(face), face.getName() + " set to both");
        }
    }

    @Test
    void aFaceClosedByHandShowsNoSlot() {
        for (Direction face : Direction.values()) {
            faces.enterManual(face, FaceConfig.flowBits(Flow.ENERGY, false));
            assertArrayEquals(new int[0], slots.through(face), face.getName());
            assertFalse(slots.allows(face, true) || slots.allows(face, false));
        }
    }
}
