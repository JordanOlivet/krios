package io.lakio.krios.storage.gametest;

import java.util.List;

import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.core.platform.Services;
import io.lakio.krios.storage.Constants;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;

/**
 * The in-world tests of Storage and Logistics (ADR-035), in core's empty arena, as
 * a generator so the class stays plain vanilla in common. They use vanilla
 * blocks only: Krios: Industry is no dependency (the user, 2026-12-06).
 */
public class StorageGameTests {

    private static final String BATCH = "krios_storage";

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(
                new TestFunction(BATCH, "storage_loads_beside_core", CoreGameTests.ARENA, 20, 0L, true,
                        StorageGameTests::storageLoadsBesideCore));
    }

    /** Both loaders load the mod under its id, with the core it requires. */
    private static void storageLoadsBesideCore(GameTestHelper helper) {
        helper.assertTrue(Services.PLATFORM.isModLoaded(Constants.MOD_ID), Constants.MOD_ID + " is not loaded");
        helper.assertTrue(Services.PLATFORM.isModLoaded(io.lakio.krios.core.Constants.MOD_ID), "krios_core is not loaded");
        helper.succeed();
    }
}
