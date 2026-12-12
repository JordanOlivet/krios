package io.lakio.krios.core.gametest;

import java.util.List;

import io.lakio.krios.core.energy.FluxResonatorBlockEntity;
import io.lakio.krios.core.koios.KoiosBalance;
import io.lakio.krios.core.registry.ModBlocks;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import team.reborn.energy.api.EnergyStorage;

/**
 * The Flux Resonator as other Fabric mods see it (ADR-053): through Team
 * Reborn Energy, the way a cable finds it. Fabric only: the common tests
 * know no loader API.
 */
public class FluxResonatorTreGameTests {

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(
                new TestFunction("krios_core_energy", "tre_pushed_into_a_resonator_arrives", CoreGameTests.ARENA,
                        100, 0L, true, FluxResonatorTreGameTests::trePushedIntoAResonatorArrives),
                new TestFunction("krios_core_energy", "two_faces_in_one_transaction_share_the_room", CoreGameTests.ARENA,
                        100, 0L, true, FluxResonatorTreGameTests::twoFacesInOneTransactionShareTheRoom));
    }

    /**
     * A cable that touches two faces pushes into both in one transaction:
     * the second face sees what the first took, or the energy it accepted
     * past the reserve's room would be destroyed at the commit.
     */
    private static void twoFacesInOneTransactionShareTheRoom(GameTestHelper helper) {
        BlockPos pos = CoreEnergyGameTests.RESONATOR;
        helper.setBlock(pos, ModBlocks.FLUX_RESONATOR.get());
        if (!(helper.getBlockEntity(pos) instanceof FluxResonatorBlockEntity resonator)) {
            throw new IllegalStateException("no Flux Resonator at " + pos);
        }
        int reserve = KoiosBalance.FLUX_RESONATOR_RESERVE;
        resonator.receive(reserve - 100, false);
        EnergyStorage top = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        EnergyStorage bottom = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.DOWN);
        try (Transaction transaction = Transaction.openOuter()) {
            long first = top.insert(100, transaction);
            long second = bottom.insert(100, transaction);
            helper.assertTrue(first == 100, "the first face accepted " + first + " of the 100 that fit");
            helper.assertTrue(second == 0, "the second face accepted " + second + " units the reserve has no room for");
            transaction.commit();
        }
        helper.assertTrue(resonator.energyStored() == reserve, "the reserve holds " + resonator.energyStored());
        helper.succeed();
    }

    /**
     * A cable finds the resonator's storage on a face, may push into it and
     * may not pull. An aborted transaction leaves the resonator as it was;
     * a committed one delivers.
     */
    private static void trePushedIntoAResonatorArrives(GameTestHelper helper) {
        BlockPos pos = CoreEnergyGameTests.RESONATOR;
        helper.setBlock(pos, ModBlocks.FLUX_RESONATOR.get());
        if (!(helper.getBlockEntity(pos) instanceof FluxResonatorBlockEntity resonator)) {
            throw new IllegalStateException("no Flux Resonator at " + pos);
        }
        EnergyStorage storage = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(storage != null, "the resonator exposes no energy storage");
        helper.assertTrue(storage.supportsInsertion() && !storage.supportsExtraction(), "the storage is not insert-only");
        try (Transaction aborted = Transaction.openOuter()) {
            helper.assertTrue(storage.insert(100, aborted) == 100, "a push of 100 was not accepted whole");
        }
        helper.assertTrue(resonator.energyStored() == 0, "an aborted push filled the reserve");
        try (Transaction committed = Transaction.openOuter()) {
            helper.assertTrue(storage.insert(60, committed) == 60, "a push of 60 was not accepted whole");
            helper.assertTrue(storage.insert(40, committed) == 40, "a second push of 40 was not accepted whole");
            helper.assertTrue(storage.extract(50, committed) == 0, "energy was pulled out of the resonator");
            committed.commit();
        }
        helper.assertTrue(resonator.energyStored() == 100, "100 units made " + resonator.energyStored() + " E, not 100");
        helper.succeed();
    }
}
