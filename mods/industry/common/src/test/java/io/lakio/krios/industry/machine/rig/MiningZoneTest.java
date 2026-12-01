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
