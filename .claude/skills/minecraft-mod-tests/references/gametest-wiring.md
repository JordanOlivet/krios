# GameTest wiring (Krios, 2026-11-25)

NeoForge, in the entry class (`KriosCore`, `KriosIndustry`):

    eventBus.addListener((net.neoforged.neoforge.event.RegisterGameTestsEvent event) ->
            event.register(io.lakio.krios.core.gametest.CoreGameTests.class));

NeoForge run block (`neoforge/build.gradle`, inside `runs { }`):

    gameTestServer {
        type = 'gameTestServer'
        gameDirectory = project.file('runs/gametest')
    }

Fabric, `fabric.mod.json`:

    "fabric-gametest": [
        "io.lakio.krios.core.gametest.CoreGameTests"
    ],

Fabric run block (`fabric/build.gradle`):

    gametest {
        server()
        setConfigName('Fabric Game Test')
        property('fabric-api.gametest', 'true')
        property('fabric-api.gametest.report-file', project.file('runs/gametest/junit.xml').absolutePath)
        runDir('runs/gametest')
    }

Gotcha: a block's `FORMED` property belongs to the class that declares it. Assert `NeuralCasingBlock.FORMED` on a casing, not `KoiosCoreBlock.FORMED`.
