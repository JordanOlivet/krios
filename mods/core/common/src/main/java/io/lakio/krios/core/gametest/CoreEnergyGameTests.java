package io.lakio.krios.core.gametest;

import java.util.List;
import java.util.function.Consumer;

import io.lakio.krios.core.config.KriosConfig;
import io.lakio.krios.core.energy.FluxResonatorBlockEntity;
import io.lakio.krios.core.koios.KoiosBalance;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.network.EnergySink;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.network.NetworkNode;
import io.lakio.krios.core.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/**
 * Core's energy (ADR-053): the KOIOS core's miniature generator and the
 * Flux Resonator. Core has no machine, so a test's machine is a node of
 * its own, set on a conduit: it takes the energy poured into the network.
 */
public class CoreEnergyGameTests {

    private static final String BATCH = "krios_core_energy";
    /** Against the shell's east side (the shell spans 1 to 3 on each axis). */
    public static final BlockPos RESONATOR = new BlockPos(4, 2, 2);
    private static final BlockPos MACHINE = new BlockPos(5, 2, 2);

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(
                test("the_core_alone_feeds_its_network", CoreEnergyGameTests::theCoreAloneFeedsItsNetwork),
                test("a_machine_leaves_the_pieces_their_share_of_the_reserve",
                        CoreEnergyGameTests::aMachineLeavesThePiecesTheirShareOfTheReserve),
                test("a_resonator_pours_into_the_networks_machines", CoreEnergyGameTests::aResonatorPoursIntoTheNetworksMachines),
                test("a_resonator_with_a_full_reserve_refuses", CoreEnergyGameTests::aResonatorWithAFullReserveRefuses),
                test("a_full_reserve_pours_again_when_energy_comes", CoreEnergyGameTests::aFullReservePoursAgainWhenEnergyComes),
                test("the_servers_rate_converts_what_comes_in", CoreEnergyGameTests::theServersRateConvertsWhatComesIn));
    }

    private static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction(BATCH, name, CoreGameTests.ARENA, 200, 0L, true, body);
    }

    /** A machine of the test: it takes up to {@link #room} E of what the network offers. */
    private static final class TestMachine implements NetworkNode, EnergySink {
        private final Level level;
        private final BlockPos pos;
        int room;
        int received;

        TestMachine(Level level, BlockPos pos, int room) {
            this.level = level;
            this.pos = pos;
            this.room = room;
        }

        @Override
        public BlockPos networkPos() {
            return pos;
        }

        @Override
        public Level networkLevel() {
            return level;
        }

        @Override
        public int insertNetworkEnergy(int max) {
            int taken = Math.min(max, room);
            room -= taken;
            received += taken;
            return taken;
        }
    }

    /** Something that asks the network for energy: a machine, or a conduit for its pieces. */
    private record Asker(Level networkLevel, BlockPos networkPos, boolean isMachine) implements NetworkNode {
    }

    /** A formed core, a resonator against its shell and a test machine on a conduit beside it. */
    private static TestMachine buildNetwork(GameTestHelper helper, int machineRoom) {
        CoreGameTests.buildShell(helper);
        helper.setBlock(RESONATOR, ModBlocks.FLUX_RESONATOR.get());
        helper.setBlock(MACHINE, ModBlocks.NEURAL_CONDUIT.get());
        TestMachine machine = new TestMachine(helper.getLevel(), helper.absolutePos(MACHINE), machineRoom);
        NetworkManager.addNode(machine);
        return machine;
    }

    private static FluxResonatorBlockEntity resonator(GameTestHelper helper) {
        if (!(helper.getBlockEntity(RESONATOR) instanceof FluxResonatorBlockEntity resonator)) {
            throw new IllegalStateException("no Flux Resonator at " + RESONATOR);
        }
        return resonator;
    }

    private static KoiosCoreBlockEntity core(GameTestHelper helper) {
        if (!(helper.getBlockEntity(CoreGameTests.CORE) instanceof KoiosCoreBlockEntity core)) {
            throw new IllegalStateException("no KOIOS core at " + CoreGameTests.CORE);
        }
        return core;
    }

    /**
     * A formed core makes energy with no generator on its network: its
     * reserve fills with the game time and the network draws from it. Its
     * own reserve, not full yet, does not read as a network short of energy.
     */
    private static void theCoreAloneFeedsItsNetwork(GameTestHelper helper) {
        CoreGameTests.buildShell(helper);
        helper.runAfterDelay(20, () -> {
            KoiosCoreBlockEntity core = core(helper);
            Network network = NetworkManager.networkOf(core);
            helper.assertTrue(network != null && network.isValid(), "the core's network is not valid");
            int rate = KoiosBalance.GENERATOR_RATE_PER_TICK;
            int made = core.storedNetworkEnergy();
            helper.assertTrue(made >= 19 * rate && made <= 21 * rate,
                    "20 ticks made " + made + " E, not about " + 20 * rate);
            helper.assertTrue(core.energySupplyPerTick() == rate, "the diagnostic reads a supply of " + core.energySupplyPerTick());
            helper.assertTrue(core.displayEnergyPermille() == 1000,
                    "a core alone reads as short of energy: " + core.displayEnergyPermille() + " per mille");
            int drawn = network.requestEnergy(1_000_000, new Asker(helper.getLevel(), helper.absolutePos(MACHINE), false));
            helper.assertTrue(drawn == made, "the network drew " + drawn + " E of the " + made + " made");
            helper.assertTrue(core.storedNetworkEnergy() == 0, "the reserve still holds energy after the draw");
            helper.succeed();
        });
    }

    /**
     * A machine that asks for more than the core holds takes what is above
     * the pieces' share and no more; a piece then finds that share whole,
     * and a machine finds nothing while it is not full again (ADR-059).
     */
    private static void aMachineLeavesThePiecesTheirShareOfTheReserve(GameTestHelper helper) {
        CoreGameTests.buildShell(helper);
        int kept = KoiosBalance.GENERATOR_KEPT_FOR_PIECES;
        int ticksToExceed = kept / KoiosBalance.GENERATOR_RATE_PER_TICK + 20;
        helper.runAfterDelay(ticksToExceed, () -> {
            KoiosCoreBlockEntity core = core(helper);
            Network network = NetworkManager.networkOf(core);
            helper.assertTrue(network != null && network.isValid(), "the core's network is not valid");
            int made = core.storedNetworkEnergy();
            helper.assertTrue(made > kept, "the reserve holds " + made + " E, not more than the share of " + kept);
            BlockPos pos = helper.absolutePos(MACHINE);
            int taken = network.requestEnergy(1_000_000, new Asker(helper.getLevel(), pos, true));
            helper.assertTrue(taken == made - kept, "the machine took " + taken + " E of " + made + ", not all but " + kept);
            helper.assertTrue(network.requestEnergy(1_000_000, new Asker(helper.getLevel(), pos, true)) == 0,
                    "the machine took from the pieces' share");
            int left = network.requestEnergy(kept - 10, new Asker(helper.getLevel(), pos, false));
            helper.assertTrue(left == kept - 10, "a piece found " + left + " E of the " + (kept - 10) + " it asked");
            helper.assertTrue(network.requestEnergy(1_000_000, new Asker(helper.getLevel(), pos, true)) == 0,
                    "a machine took from a share that is not full");
            helper.assertTrue(core.storedNetworkEnergy() == 10, "the reserve holds " + core.storedNetworkEnergy() + " E, not 10");
            helper.succeed();
        });
    }

    /**
     * Energy pushed into a resonator goes at once to the network's machines;
     * what they have no room for waits in its reserve, and the diagnostic
     * reads what came in.
     */
    private static void aResonatorPoursIntoTheNetworksMachines(GameTestHelper helper) {
        TestMachine machine = buildNetwork(helper, 300);
        helper.runAfterDelay(2, () -> {
            FluxResonatorBlockEntity resonator = resonator(helper);
            int health;
            long accepted;
            try {
                health = core(helper).displayEnergyPermille();
                accepted = resonator.receive(500, false);
            } finally {
                NetworkManager.removeNode(machine);
            }
            helper.assertTrue(health == 1000, "a resonator's empty reserve reads as a network short of energy: "
                    + health + " per mille");
            helper.assertTrue(accepted == 500, "the resonator accepted " + accepted + " of 500");
            helper.assertTrue(machine.received == 300, "the machine received " + machine.received + " E, not 300");
            helper.assertTrue(resonator.energyStored() == 200, "the reserve holds " + resonator.energyStored() + " E, not 200");
            helper.assertTrue(resonator.energySupplyPerTick() == 500,
                    "the diagnostic reads a supply of " + resonator.energySupplyPerTick() + ", not 500");
            helper.succeed();
        });
    }

    /**
     * On no valid network a resonator keeps what it gets, up to its reserve,
     * then refuses: nothing is destroyed. A simulated push changes nothing.
     */
    private static void aResonatorWithAFullReserveRefuses(GameTestHelper helper) {
        helper.setBlock(RESONATOR, ModBlocks.FLUX_RESONATOR.get());
        FluxResonatorBlockEntity resonator = resonator(helper);
        int reserve = KoiosBalance.FLUX_RESONATOR_RESERVE;
        helper.assertTrue(resonator.receive(500, true) == 500, "a simulated push of 500 was not accepted whole");
        helper.assertTrue(resonator.energyStored() == 0, "a simulated push filled the reserve");
        long accepted = resonator.receive(reserve + 5000L, false);
        helper.assertTrue(accepted == reserve, "the resonator accepted " + accepted + ", not its reserve of " + reserve);
        helper.assertTrue(resonator.receive(1, false) == 0, "a full reserve accepted more");
        helper.assertTrue(resonator.energyStored() == reserve, "the reserve holds " + resonator.energyStored());
        helper.succeed();
    }

    /**
     * A reserve the machines had no room for is offered again at the next
     * push: a resonator that filled up does not stay closed once they have room.
     */
    private static void aFullReservePoursAgainWhenEnergyComes(GameTestHelper helper) {
        TestMachine machine = buildNetwork(helper, 0);
        helper.runAfterDelay(2, () -> {
            FluxResonatorBlockEntity resonator = resonator(helper);
            int reserve = KoiosBalance.FLUX_RESONATOR_RESERVE;
            long accepted;
            try {
                resonator.receive(reserve, false);
                machine.room = 400;
                accepted = resonator.receive(50, false);
            } finally {
                NetworkManager.removeNode(machine);
            }
            helper.assertTrue(machine.received == 400, "the machine received " + machine.received + " E, not 400");
            helper.assertTrue(accepted == 50, "the resonator accepted " + accepted + " of 50");
            helper.assertTrue(resonator.energyStored() == reserve - 400 + 50,
                    "the reserve holds " + resonator.energyStored() + " E, not " + (reserve - 400 + 50));
            helper.succeed();
        });
    }

    /** The server's energy_conversion sets the E made from one unit of another mod's energy. */
    private static void theServersRateConvertsWhatComesIn(GameTestHelper helper) {
        helper.setBlock(RESONATOR, ModBlocks.FLUX_RESONATOR.get());
        FluxResonatorBlockEntity resonator = resonator(helper);
        MinecraftServer server = helper.getLevel().getServer();
        long accepted;
        try {
            KriosConfig.set(server, KriosConfig.Key.ENERGY_CONVERSION, 0.5);
            accepted = resonator.receive(100, false);
        } finally {
            KriosConfig.set(server, KriosConfig.Key.ENERGY_CONVERSION, 1.0);
        }
        helper.assertTrue(accepted == 100, "the resonator accepted " + accepted + " of 100");
        helper.assertTrue(resonator.energyStored() == 50, "100 units at a half made " + resonator.energyStored() + " E, not 50");
        helper.succeed();
    }
}
