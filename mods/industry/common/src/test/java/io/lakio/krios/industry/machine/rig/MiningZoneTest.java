package io.lakio.krios.industry.machine.rig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.lakio.krios.industry.IndustryBalance;
import io.lakio.krios.industry.machine.MachineTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class MiningZoneTest {

    @Test
    void theDefaultZoneIsOneChunkBehindTheMachineDownToTheBottom() {
        BlockPos machine = new BlockPos(100, 70, 200);
        // The screen faces south: the zone lies north, the first row touching the machine.
        MiningZone zone = MiningZone.behind(machine, Direction.NORTH, MiningZone.DEFAULT_SIDE, -64);
        assertEquals(16, zone.sizeX());
        assertEquals(16, zone.sizeZ());
        assertEquals(199, zone.maxZ());
        assertEquals(184, zone.minZ());
        assertEquals(92, zone.minX());
        assertEquals(107, zone.maxX());
        assertEquals(70, zone.maxY());
        assertEquals(-64, zone.minY());
        assertFalse(zone.contains(machine));
        assertTrue(zone.contains(machine.north()));
    }

    @Test
    void extentsGoBackToTheSameBoxOnEveryFacing() {
        BlockPos machine = new BlockPos(-37, 12, 451);
        MiningZone.Extents drawn = new MiningZone.Extents(3, 40, 25, -20, 30);
        for (Direction back : Direction.Plane.HORIZONTAL) {
            MiningZone zone = MiningZone.of(machine, back, drawn);
            assertEquals(drawn, zone.extents(machine, back), back.getName());
            assertEquals(44 * 25 * 51, zone.volume(), back.getName());
            // The side against the machine is the row right behind it.
            assertTrue(zone.contains(machine.relative(back).atY(0)), back.getName());
            assertFalse(zone.contains(machine.atY(0)), back.getName());
        }
    }

    @Test
    void leftAndRightAreSeenFromTheMachineLookingBehindIt() {
        BlockPos machine = new BlockPos(0, 64, 0);
        // Behind is north: the left is west, the right east.
        MiningZone zone = MiningZone.of(machine, Direction.NORTH, new MiningZone.Extents(2, 5, 3, 60, 64));
        assertEquals(-2, zone.minX());
        assertEquals(5, zone.maxX());
        assertEquals(-3, zone.minZ());
        assertEquals(-1, zone.maxZ());
    }

    @Test
    void theDefaultZoneIsTheDefaultExtents() {
        BlockPos machine = new BlockPos(100, 70, 200);
        MiningZone zone = MiningZone.behind(machine, Direction.EAST, MiningZone.DEFAULT_SIDE, -64);
        assertEquals(new MiningZone.Extents(8, 7, 16, -64, 70), zone.extents(machine, Direction.EAST));
    }

    @Test
    void clampKeepsTheMachineColumnTheSideLimitAndTheWorld() {
        MiningZone.Extents wild = new MiningZone.Extents(-4, 900, 0, 500, -900);
        MiningZone.Extents kept = wild.clamp(256, -64, 319);
        assertEquals(0, kept.left());
        assertEquals(255, kept.right());
        assertEquals(256, kept.width());
        assertEquals(1, kept.depth());
        assertEquals(-64, kept.top());
        assertEquals(-64, kept.bottom());
        MiningZone.Extents wide = new MiningZone.Extents(300, 300, 999, -999, 999).clamp(256, -64, 319);
        assertEquals(new MiningZone.Extents(255, 0, 256, -64, 319), wide);
        MiningZone.Extents fine = new MiningZone.Extents(10, 12, 40, 0, 63);
        assertEquals(fine, fine.clamp(256, -64, 319));
    }

    @Test
    void zoneEditButtonsCarryEveryFieldAndValue() {
        int[] values = {-4096, -2032, -64, 0, 1, 255, 256, 2031, 4095};
        Set<Integer> ids = new HashSet<>();
        for (int field = 0; field < ZoneEditButtons.FIELD_COUNT; field++) {
            for (int value : values) {
                int id = ZoneEditButtons.encode(field, value);
                assertTrue(ZoneEditButtons.isField(id));
                assertEquals(field, ZoneEditButtons.field(id));
                assertEquals(value, ZoneEditButtons.value(id));
                assertTrue(ids.add(id));
            }
        }
        // Clear of the machine and face buttons, and a value past the span is clamped, not wrapped.
        assertFalse(ZoneEditButtons.isField(QuantumMiningRigBlockEntity.BUTTON_ZONE_APPLY));
        assertFalse(ZoneEditButtons.isField(95));
        assertEquals(4095, ZoneEditButtons.value(ZoneEditButtons.encode(ZoneEditButtons.FIELD_TOP, 99_999)));
        assertEquals(ZoneEditButtons.FIELD_TOP,
                ZoneEditButtons.field(ZoneEditButtons.encode(ZoneEditButtons.FIELD_TOP, 99_999)));
        MiningZone.Extents e = new MiningZone.Extents(1, 2, 3, -4, 5);
        assertEquals(e, ZoneEditButtons.extents(ZoneEditButtons.fields(e)));
    }

    @Test
    void filterButtonsCarryTheirOperationAndIndex() {
        Set<Integer> ids = new HashSet<>();
        int[] indexes = {0, 1, 1234, (1 << 20) - 1};
        for (int op = RigFilter.OP_ADD_BLOCK; op <= RigFilter.OP_REMOVE_SAMPLE; op++) {
            for (int index : indexes) {
                int id = RigFilter.encode(op, index);
                assertTrue(RigFilter.isButton(id));
                assertEquals(op, RigFilter.op(id));
                assertEquals(index, RigFilter.index(id));
                assertTrue(ids.add(id));
                // Clear of the zone map's fields and of the machine's own buttons.
                assertFalse(ZoneEditButtons.isField(id));
            }
        }
        assertTrue(RigFilter.isSampleButton(RigFilter.encode(RigFilter.OP_ADD_SAMPLE, 3)));
        assertTrue(RigFilter.isSampleButton(RigFilter.encode(RigFilter.OP_REMOVE_SAMPLE, 3)));
        assertFalse(RigFilter.isSampleButton(RigFilter.encode(RigFilter.OP_ADD_TAG, 3)));
        assertFalse(RigFilter.isButton(QuantumMiningRigBlockEntity.BUTTON_FILTER_CLEAR));
        assertFalse(RigFilter.isButton(ZoneEditButtons.encode(ZoneEditButtons.FIELD_TOP, 4095)));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> RigFilter.encode(RigFilter.OP_ADD_TAG, 1 << 20));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> RigFilter.encode(7, 0));
    }

    @Test
    void slicesCoverEveryCellOnceAndStayInsideTheirChunk() {
        // 20 x 18 cells straddling four chunks on each axis border.
        MiningZone zone = new MiningZone(-6, 0, 10, 13, 2, 27);
        List<MiningZone.Slice> slices = zone.slices();
        assertEquals(4, slices.size());
        Set<BlockPos> seen = new HashSet<>();
        for (MiningZone.Slice slice : slices) {
            for (int y = zone.maxY(); y >= zone.minY(); y--) {
                for (int i = 0; i < slice.cellsPerLayer(); i++) {
                    BlockPos cell = slice.cell(y, i);
                    assertEquals(slice.chunkX(), cell.getX() >> 4);
                    assertEquals(slice.chunkZ(), cell.getZ() >> 4);
                    assertTrue(zone.contains(cell), cell + " is outside the zone");
                    assertTrue(seen.add(cell), cell + " is mined twice");
                }
            }
        }
        assertEquals(zone.volume(), seen.size());
    }

    @Test
    void slicesGoRowByRowOfChunks() {
        List<MiningZone.Slice> slices = new MiningZone(0, 0, 0, 31, 0, 31).slices();
        assertEquals(List.of(0, 1, 0, 1), slices.stream().map(MiningZone.Slice::chunkX).toList());
        assertEquals(List.of(0, 0, 1, 1), slices.stream().map(MiningZone.Slice::chunkZ).toList());
    }

    @Test
    void theZoneSurvivesASave() {
        MiningZone zone = new MiningZone(-3, -64, 5, 12, 80, 20);
        CompoundTag tag = new CompoundTag();
        zone.save(tag);
        assertEquals(zone, MiningZone.load(tag));
        assertEquals(null, MiningZone.load(new CompoundTag()));
    }

    @Test
    void thePaceIs16BlocksASecondAtTierTwoAnd80WithFourSpeedTwo() {
        int wakesPerSecond = 20 / IndustryBalance.ZONE_ACTIVE_DELAY_TICKS;
        int tier2 = IndustryBalance.ZONE_ACTIONS_BASE * MachineTiers.speedFactor(2);
        int offline = IndustryBalance.ZONE_ACTIONS_BASE * MachineTiers.speedFactor(1);
        int perBlock = IndustryBalance.MINE_TIME_UNITS;
        assertEquals(16, IndustryBalance.rigWakeUnits(tier2, 0) / perBlock * wakesPerSecond);
        assertEquals(8, IndustryBalance.rigWakeUnits(offline, 0) / perBlock * wakesPerSecond);
        assertEquals(80, IndustryBalance.rigWakeUnits(tier2, 8) / perBlock * wakesPerSecond);
    }

    @Test
    void aSkippedCellTakesASixteenthOfAMinedBlock() {
        assertEquals(16, IndustryBalance.MINE_TIME_UNITS / IndustryBalance.SKIP_TIME_UNITS);
    }

    @Test
    void harderBlocksCostMore() {
        assertTrue(IndustryBalance.mineEnergy(0.5F) < IndustryBalance.mineEnergy(1.5F));
        assertTrue(IndustryBalance.mineEnergy(1.5F) < IndustryBalance.mineEnergy(50F));
        assertEquals(IndustryBalance.MINE_ENERGY_BASE, IndustryBalance.mineEnergy(0F));
    }
}
