package io.lakio.krios.core.gametest;

import java.util.List;

import io.lakio.krios.core.energy.FluxResonatorBlockEntity;
import io.lakio.krios.core.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * The Flux Resonator as other NeoForge mods see it (ADR-053): through the
 * FE capability, the way a cable finds it. NeoForge only: the common tests
 * know no loader API.
 */
public class FluxResonatorFeGameTests {

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(new TestFunction("krios_core_energy", "fe_pushed_into_a_resonator_arrives", CoreGameTests.ARENA,
                100, 0L, true, FluxResonatorFeGameTests::fePushedIntoAResonatorArrives));
    }

    /** A cable finds the resonator's FE storage on a face, may push into it and may not pull. */
    private static void fePushedIntoAResonatorArrives(GameTestHelper helper) {
        BlockPos pos = CoreEnergyGameTests.RESONATOR;
        helper.setBlock(pos, ModBlocks.FLUX_RESONATOR.get());
        IEnergyStorage storage = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,
                helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(storage != null, "the resonator exposes no FE storage");
        helper.assertTrue(storage.canReceive() && !storage.canExtract(), "the FE storage is not receive-only");
        helper.assertTrue(storage.receiveEnergy(100, true) == 100, "a simulated push of 100 FE was not accepted whole");
        helper.assertTrue(storage.getEnergyStored() == 0, "a simulated push filled the reserve");
        helper.assertTrue(storage.receiveEnergy(100, false) == 100, "a push of 100 FE was not accepted whole");
        if (!(helper.getBlockEntity(pos) instanceof FluxResonatorBlockEntity resonator)) {
            throw new IllegalStateException("no Flux Resonator at " + pos);
        }
        helper.assertTrue(resonator.energyStored() == 100, "100 FE made " + resonator.energyStored() + " E, not 100");
        helper.assertTrue(storage.extractEnergy(50, false) == 0, "FE was pulled out of the resonator");
        helper.succeed();
    }
}
