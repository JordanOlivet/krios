package io.lakio.krios.industry;

import io.lakio.krios.core.energy.EnergyBuffer;
import io.lakio.krios.industry.fluid.LavaFluidHandler;
import io.lakio.krios.industry.machine.reactor.ThermalReactorBlockEntity;
import io.lakio.krios.core.platform.NeoForgeRegistrar;
import io.lakio.krios.industry.registry.ModBlockEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;

@Mod(Constants.MOD_ID)
public class KriosIndustry {

    public KriosIndustry(IEventBus eventBus) {
        // init() fills the deferred registers; attach() hands them to the bus
        // before registry events fire.
        CommonClass.init();
        NeoForgeRegistrar.attach(eventBus, Constants.MOD_ID);
        eventBus.addListener(KriosIndustry::registerCapabilities);
        // ADR-042: the chunk-loading modules' tickets, laid again once the levels exist.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.server.ServerStartedEvent event) -> io.lakio.krios.industry.machine.zone.ZoneChunkLoads
                        .restoreAll(event.getServer()));
        // ADR-035: NeoForge fires this only where game tests are enabled, never in production.
        eventBus.addListener((net.neoforged.neoforge.event.RegisterGameTestsEvent event) -> event
                .register(io.lakio.krios.industry.gametest.IndustryGameTests.class));
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // A configured face is a complete contract (design): it also gates
        // third-party FE access. Virgin faces stay exposed (vanilla behavior).
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.THERMAL_REACTOR.get(),
                (reactor, side) -> side == null || reactor.allowsEnergyExtract(side)
                        ? new ExtractOnlyEnergyStorage(reactor.getEnergy()) : null);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.MAGMA_REACTOR.get(),
                (reactor, side) -> side == null || reactor.allowsEnergyExtract(side)
                        ? new ExtractOnlyEnergyStorage(reactor.getEnergy()) : null);
        // Lava from other mods' pipes (ADR-039): in through virgin and FLUID-in
        // faces, out only through manual FLUID-out faces, read on each call.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.MAGMA_REACTOR.get(),
                LavaFluidHandler::new);
        // Photon array: no face config (v1 scope), every side is extractable.
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.PHOTON_ARRAY.get(),
                (array, side) -> new ExtractOnlyEnergyStorage(array.getEnergy()));
    }

    /** FE view of the internal buffer: neighbors may pull, never push. */
    private record ExtractOnlyEnergyStorage(EnergyBuffer buffer) implements IEnergyStorage {

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            if (simulate) {
                return Math.min(Math.min(maxExtract, buffer.getMaxExtract()), buffer.getStored());
            }
            return buffer.extract(maxExtract);
        }

        @Override
        public int getEnergyStored() {
            return buffer.getStored();
        }

        @Override
        public int getMaxEnergyStored() {
            return buffer.getCapacity();
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    }
}
