# Krios client acceptance: every terminal opened, read and photographed. "state" gives
# what the open terminal shows as data (core's Rehearsal extension), "krios set" and
# "krios press" reach a control by its name.
# The base matches the server scenario: KOIOS shell at 4..6, a conduit trunk on z=3,
# line machines on z=2, zone machines on z=4. The player stands on z=0..1.
world krios_screens create 20261123
wait ticks 60
# A new world spawns the player anywhere: go to the test area and keep its chunks
# loaded before building (a command on an unloaded position does nothing).
# Creative: a player who joined a server is in survival and would not outlive the fall.
command gamemode creative
tp 8.5 220 0.5 0 20
command forceload add -16 -16 47 31
wait ticks 80
command gamerule sendCommandFeedback false
command gamerule doMobSpawning false
command gamerule doDaylightCycle false
command gamerule doWeatherCycle false
command time set noon
command weather clear
command kill @e[type=!minecraft:player]
command fill 0 199 -12 47 210 15 minecraft:air
command fill 0 199 -12 47 199 15 minecraft:stone
command fill 4 200 4 6 202 6 krios_core:neural_casing
command setblock 5 201 5 krios_core:koios_core
command fill 4 200 3 44 200 3 krios_core:neural_conduit
command setblock 8 200 2 krios_industry:thermal_reactor
command setblock 8 201 2 minecraft:chest
command setblock 10 200 2 krios_industry:photon_array
command setblock 12 200 2 krios_industry:fractal_grinder
command setblock 14 200 2 krios_industry:plasma_forge
command setblock 16 200 2 krios_industry:fractal_grinder_tier2
command setblock 18 200 2 krios_industry:magma_reactor
command setblock 10 200 4 krios_industry:chrono_farmer[facing=north]
command setblock 14 200 4 krios_industry:cyclic_forester[facing=north]
command setblock 18 200 4 krios_industry:quantum_lure[facing=north]
command setblock 22 200 4 krios_industry:breeding_pod[facing=north]
command setblock 26 200 4 krios_industry:harvest_pod[facing=north]
command setblock 30 200 4 krios_industry:phase_death_field[facing=north]
command setblock 34 200 4 krios_industry:bio_synthesizer[facing=north]
command setblock 38 200 4 krios_industry:quantum_mining_rig[facing=north]
command item replace block 8 200 2 container.0 with minecraft:coal_block 16
command item replace block 12 200 2 container.0 with minecraft:cobblestone 32
command item replace block 14 200 2 container.0 with minecraft:raw_iron 16
command item replace block 16 200 2 container.0 with krios_core:chronite_ore 8
# A lava bucket pours into the Magma Reactor's tank; two Energy points in its bay,
# one counts on a tier 1 core (ADR-039).
command item replace block 18 200 2 container.0 with minecraft:lava_bucket
command item replace block 18 200 2 container.2 with krios_industry:energy_module
command item replace block 18 200 2 container.3 with krios_industry:energy_module
# Four Yield points in the tier 1 grinder's bay: two count (ADR-038).
command item replace block 12 200 2 container.4 with krios_industry:yield_module_mk2
command item replace block 12 200 2 container.5 with krios_industry:yield_module_mk2
command item replace block 10 200 4 container.0 with minecraft:wheat_seeds 32
command clear @s
tp 8.5 200 0.5 0 20
wait ticks 120
state

# Line machines.
use 8 200 2
wait screen
wait ticks 8
wait until krios.title Thermal Reactor
wait until krios.status 1
wait until krios.voice gui.krios_industry.voice.thermal_reactor.working
wait until krios.tier 1
state
#expect state krios.title Thermal Reactor
#expect state krios.status 1
#expect state krios.voice gui.krios_industry.voice.thermal_reactor.working
#expect state krios.tier 1
screenshot 01-thermal-reactor
# The faces panel, by its name: where its tab sits is the layout's business, and
# whether it was left open by an earlier run no longer matters.
krios set panel.faces on
wait until krios.panels.faces true
state
#expect state krios.panels.faces true
screenshot 02-thermal-reactor-faces
krios set panel.faces off
wait until krios.panels.faces false
state
#expect state krios.panels.faces false
close
wait ticks 5

tp 10.5 200 0.5 0 20
wait ticks 15
use 10 200 2
wait screen
wait ticks 8
wait until krios.title Photon Array
wait until krios.status 1
state
#expect state krios.title Photon Array
#expect state krios.status 1
screenshot 03-photon-array
close
wait ticks 5

tp 12.5 200 0.5 0 20
wait ticks 15
use 12 200 2
wait screen
wait ticks 8
wait until krios.title Fractal Grinder
wait until krios.voice gui.krios_industry.voice.fractal_grinder.working
wait until krios.tier 1
wait until krios.distribution fill_first
wait until krios.stats.yield +50 % · 2/2
state
#expect state krios.title Fractal Grinder
#expect state krios.voice gui.krios_industry.voice.fractal_grinder.working
#expect state krios.tier 1
#expect state krios.distribution fill_first
#expect state krios.stats.yield +50 % · 2/2
krios set panel.stats on
wait until krios.panels.stats true
state
#expect state krios.panels.stats true
cursor slot 2
wait ticks 5
screenshot 04-fractal-grinder
cursor off
close
wait ticks 5

tp 14.5 200 0.5 0 20
wait ticks 15
use 14 200 2
wait screen
wait ticks 8
wait until krios.title Plasma Forge
wait until krios.voice gui.krios_industry.voice.plasma_forge.working
state
#expect state krios.title Plasma Forge
#expect state krios.voice gui.krios_industry.voice.plasma_forge.working
screenshot 05-plasma-forge
close
wait ticks 5

tp 16.5 200 0.5 0 20
wait ticks 15
use 16 200 2
wait screen
wait ticks 8
wait until krios.title Fractal Grinder
wait until krios.tier 2
wait until krios.effectiveTier 1
wait until krios.energyCapacity 16000
state
#expect state krios.title Fractal Grinder
#expect state krios.tier 2
#expect state krios.effectiveTier 1
#expect state krios.energyCapacity 16000
screenshot 06-fractal-grinder-tier2
# The distribution toggle goes through the server and comes back in the menu's data;
# switching to balance spreads what the columns already hold at once.
command item replace block 16 200 2 container.0 with minecraft:stick 31
command item replace block 16 200 2 container.1 with air
wait ticks 5
krios set distribution on
wait until krios.distribution balance
state
#expect state krios.distribution balance
screen
#expect slot 0 minecraft:stick x16
#expect slot 1 minecraft:stick x15
krios set distribution off
wait until krios.distribution fill_first
state
#expect state krios.distribution fill_first
close
wait ticks 5

# The Magma Reactor: born at tier 2, capped at tier 1 by this core. One burn cycle
# (100 mB) is drawn from the poured bucket and lasts 2000 ticks at this pace.
tp 18.5 200 0.5 0 20
wait ticks 15
use 18 200 2
wait screen
wait ticks 8
wait until krios.title Magma Reactor
wait until krios.voice gui.krios_industry.voice.magma_reactor.working
wait until krios.tier 2
wait until krios.effectiveTier 1
wait until krios.energyCapacity 200000
wait until krios.lava 900
wait until krios.lavaCapacity 16000
wait until krios.stats.energy_bonus +25 % · 1/1
state
#expect state krios.title Magma Reactor
#expect state krios.voice gui.krios_industry.voice.magma_reactor.working
#expect state krios.tier 2
#expect state krios.effectiveTier 1
#expect state krios.energyCapacity 200000
#expect state krios.lava 900
#expect state krios.lavaCapacity 16000
#expect state krios.stats.energy_bonus +25 % · 1/1
krios set panel.stats on
wait ticks 3
krios set panel.faces on
wait until krios.panels.stats true
wait until krios.panels.faces true
state
#expect state krios.panels.stats true
#expect state krios.panels.faces true
screenshot 06b-magma-reactor
krios set panel.faces off
wait ticks 3
# A click on a panel that misses its slots keeps the stack in hand (vanilla would throw
# it): the empty bucket picked up, a click on the stats panel's blank, still carried.
screen
#expect slot 1 minecraft:bucket x1
cursor slot 1
click
wait ticks 3
krios press panel.stats.body
wait ticks 5
screen
#expect carried minecraft:bucket x1
#expect slot 1 empty
cursor off
close
wait ticks 5

# Zone machines.
tp 10.5 200 1.5 0 20
wait ticks 15
use 10 200 4
wait screen
wait ticks 8
wait until krios.title Chrono Farmer
wait until krios.voice gui.krios_industry.voice.chrono_farmer.empty_zone
state
#expect state krios.title Chrono Farmer
#expect state krios.voice gui.krios_industry.voice.chrono_farmer.empty_zone
screenshot 07-chrono-farmer
close
wait ticks 5

tp 14.5 200 1.5 0 20
wait ticks 15
use 14 200 4
wait screen
wait ticks 8
wait until krios.title Cyclic Forester
state
#expect state krios.title Cyclic Forester
screenshot 08-cyclic-forester
close
wait ticks 5

tp 18.5 200 1.5 0 20
wait ticks 15
use 18 200 4
wait screen
wait ticks 8
wait until krios.title Quantum Lure
state
#expect state krios.title Quantum Lure
screenshot 09-quantum-lure
close
wait ticks 5

tp 22.5 200 1.5 0 20
wait ticks 15
use 22 200 4
wait screen
wait ticks 8
wait until krios.title Breeding Pod
state
#expect state krios.title Breeding Pod
screenshot 10-breeding-pod
close
wait ticks 5

tp 26.5 200 1.5 0 20
wait ticks 15
use 26 200 4
wait screen
wait ticks 8
wait until krios.title Harvest Pod
state
#expect state krios.title Harvest Pod
screenshot 11-harvest-pod
close
wait ticks 5

tp 30.5 200 1.5 0 20
wait ticks 15
use 30 200 4
wait screen
wait ticks 8
wait until krios.title Phase Death Field
state
#expect state krios.title Phase Death Field
screenshot 12-phase-death-field
close
wait ticks 5

tp 34.5 200 1.5 0 20
wait ticks 15
use 34 200 4
wait screen
wait ticks 8
wait until krios.title Bio Synthesizer
state
#expect state krios.title Bio Synthesizer
screenshot 13-bio-synthesizer
close
wait ticks 5

# The Quantum Mining Rig (ADR-040): it waits for the order, Start runs it,
# a second press pauses it.
tp 38.5 200 1.5 0 20
wait ticks 15
use 38 200 4
wait screen
wait ticks 8
wait until krios.title Quantum Mining Rig
wait until krios.running false
wait until krios.voice gui.krios_industry.voice.quantum_mining_rig.waiting_order
wait until krios.zone 16x16 y-64..200
wait until krios.chunksLoaded 4
wait until krios.maxSide 256
wait until krios.refused 0
state
#expect state krios.title Quantum Mining Rig
#expect state krios.running false
#expect state krios.voice gui.krios_industry.voice.quantum_mining_rig.waiting_order
#expect state krios.zone 16x16 y-64..200
#expect state krios.chunksLoaded 4
#expect state krios.maxSide 256
#expect state krios.refused 0
screenshot 13b-quantum-mining-rig
# The Silk Touch module (ADR-040, PR 5): in the bay on the network, it wins
# over Fortune and the Stats panel's Fortune row reads Silk; taken out, it does not.
command item replace block 38 200 4 container.9 with krios_industry:silk_touch_module
wait until krios.silkTouch true
state
#expect state krios.silkTouch true
krios set panel.stats on
wait ticks 2
screenshot 13b1-rig-silk-touch
command item replace block 38 200 4 container.9 with minecraft:air
wait until krios.silkTouch false
state
#expect state krios.silkTouch false
krios press start
wait until krios.running true
state
#expect state krios.running true
krios press start
wait until krios.running false
wait until krios.voice gui.krios_industry.voice.quantum_mining_rig.paused
state
#expect state krios.running false
#expect state krios.voice gui.krios_industry.voice.quantum_mining_rig.paused
# The zone map (PR 2): the Zone annex opens it over the terminal; the far
# side is dragged 40 pixels south (10 blocks at 4 pixels a block), the top
# lowered by one, and Apply makes it the Rig's zone. The drag goes through
# the game's own mouse path (Rehearsal's cursor point and drag).
# Stacks in the inventory under the map: their count text must not show through it.
command give @s minecraft:cobblestone 37
command give @s minecraft:dirt 64
wait ticks 5
krios set panel.zone on
krios press zone.edit
wait until krios.zonemap.open true
wait until krios.zonemap.zone 16x16 y-64..200
wait until krios.zonemap.pixelsPerBlock 4.0
wait until krios.zonemap.canApply false
state
#expect state krios.zonemap.open true
#expect state krios.zonemap.zone 16x16 y-64..200
#expect state krios.zonemap.pixelsPerBlock 4.0
#expect state krios.zonemap.canApply false
cursor point zonemap.side.depth
drag 0 40
cursor off
krios press zonemap.top.down
wait until krios.zonemap.depth 26
wait until krios.zonemap.zone 16x26 y-64..199
wait until krios.zonemap.canApply true
state
#expect state krios.zonemap.depth 26
#expect state krios.zonemap.zone 16x26 y-64..199
#expect state krios.zonemap.canApply true
screenshot 13c-rig-zone-map
krios press zonemap.apply
wait until krios.zone 16x26 y-64..199
wait until krios.zonemap.canApply false
state
#expect state krios.zone 16x26 y-64..199
#expect state krios.zonemap.canApply false
krios press zonemap.close
wait until krios.zonemap.open false
wait until krios.running false
state
#expect state krios.zonemap.open false
#expect state krios.running false
command clear @s minecraft:cobblestone
command clear @s minecraft:dirt
# The filter (PR 3): the Filter annex opens the window and the survey reads the
# zone's chunks; a tag is checked from the tree and shows in the Checked view; a
# block from the window's inventory grid heads the tree; Uncheck all empties the filter.
krios set panel.filter on
krios press filter.edit
wait until 30 krios.filter.open true
wait until 30 krios.filter.surveying false
wait until 30 krios.filter.view survey
wait until 30 krios.filter.chunksLoaded 4
wait until 30 krios.filterSize 0
state
#expect state krios.filter.open true
#expect state krios.filter.surveying false
#expect state krios.filter.view survey
#expect state krios.filter.chunksLoaded 4
#expect state krios.filterSize 0
screenshot 13d-rig-filter
# The scrollbar: its thumb, caught and dragged down past the track's end,
# scrolls the list to its end; dragged back up, to its top (the wheel
# alone moved it before). The drag goes through the game's own mouse path.
state
#expect state krios.filter.scroll 0
#expect state krios.filter.atEnd false
cursor point filter.scrollbar
drag 0 200
cursor off
state
#expect state krios.filter.atEnd true
screenshot 13d1-rig-filter-scrolled
cursor point filter.scrollbar
drag 0 -200
cursor off
state
#expect state krios.filter.scroll 0
krios press filter.tag.minecraft:base_stone_overworld
wait until krios.filterSize 1
wait until krios.filter.checked tag.minecraft:base_stone_overworld
wait until krios.running false
state
#expect state krios.filterSize 1
#expect state krios.filter.checked tag.minecraft:base_stone_overworld
#expect state krios.running false
command item replace entity @s hotbar.8 with minecraft:obsidian
command item replace entity @s hotbar.7 with minecraft:stick
wait ticks 5
# A click on a block of the window's inventory grid brings it into the list; a
# stick is not a block and is ignored; the items stay where they are.
krios press filter.inv.7
krios press filter.inv.8
wait until krios.filter.samples minecraft:obsidian
wait until krios.filter.sampleCount 1
state
#expect state krios.filter.samples minecraft:obsidian
#expect state krios.filter.sampleCount 1
screen
#expect slot 48 minecraft:obsidian x1
#expect carried empty
screenshot 13e-rig-filter-brought-in
# A stack held on the cursor shows above the window (the depth is cleared after it).
slot 48
cursor point filter.list
wait ticks 2
screen
#expect carried minecraft:obsidian x1
screenshot 13e2-rig-filter-carried
cursor off
slot 48
# One of its tags checked, then the block taken off the list: the check stays.
krios press filter.tag.c:obsidians
wait until krios.filterSize 2
state
#expect state krios.filterSize 2
krios press filter.unsample.minecraft:obsidian
wait until krios.filter.sampleCount 0
wait until krios.filterSize 2
state
#expect state krios.filter.sampleCount 0
#expect state krios.filterSize 2
krios press filter.view.checked
wait until krios.filter.view checked
wait until krios.filter.rows 2
state
#expect state krios.filter.view checked
#expect state krios.filter.rows 2
screenshot 13f-rig-filter-checked
krios press filter.clear
wait until krios.filterSize 0
state
#expect state krios.filterSize 0
krios press filter.close
wait until krios.filter.open false
state
#expect state krios.filter.open false
command clear @s minecraft:obsidian
command clear @s minecraft:stick
close
wait ticks 5

# KOIOS: a casing of the formed shell opens the core, then the Codex.
tp 5.5 200 1.5 0 10
wait ticks 15
use 5 200 4
wait screen
wait ticks 8
wait until krios.title K.O.I.O.S. Core
wait until krios.formed true
wait until krios.level 1
wait until krios.tier 1
wait until krios.unlocks.speed false
wait until krios.codexUnread true
wait until krios.codex.open false
state
#expect state krios.title K.O.I.O.S. Core
#expect state krios.formed true
#expect state krios.level 1
#expect state krios.tier 1
#expect state krios.unlocks.speed false
#expect state krios.codexUnread true
#expect state krios.codex.open false
screenshot 14-koios-core
# The Codex: opening it tells the core what was seen (the badge goes out), its
# entries come in the registered order, and the ones above the core's level stay locked.
krios set codex on
wait until krios.codex.open true
wait until krios.codexUnread false
wait until krios.codex.page koios
wait until krios.codex.entries koios,progression,diversity,thermal_reactor,magma_reactor,photon_array,fractal_grinder,plasma_forge,chrono_farmer,cyclic_forester,quantum_lure,breeding_pod,harvest_pod,phase_death_field,bio_synthesizer,quantum_mining_rig,network,conduit,energy,calibrator
wait until krios.codex.locked modules,critical
state
#expect state krios.codex.open true
#expect state krios.codexUnread false
#expect state krios.codex.page koios
#expect state krios.codex.entries koios,progression,diversity,thermal_reactor,magma_reactor,photon_array,fractal_grinder,plasma_forge,chrono_farmer,cyclic_forester,quantum_lure,breeding_pod,harvest_pod,phase_death_field,bio_synthesizer,quantum_mining_rig,network,conduit,energy,calibrator
#expect state krios.codex.locked modules,critical
screenshot 15-codex
krios press codex.entry.progression
wait until krios.codex.page progression
state
#expect state krios.codex.page progression
# The Calibrator's entry is below the sidebar's viewport, so it is no control yet.
#expect state krios.codex.scroll 0
#expect state krios.controls.codex.entry.calibrator absent
screenshot 15b-codex-progression
# Pressing it turns the wheel over the list until its row shows, then clicks the row.
krios press codex.entry.calibrator
wait until krios.codex.page calibrator
wait until krios.controls.codex.entry.calibrator on
wait until krios.controls.codex.entry.koios absent
state
#expect state krios.codex.page calibrator
#expect state krios.controls.codex.entry.calibrator on
#expect state krios.controls.codex.entry.koios absent
screenshot 15c-codex-calibrator
krios set codex off
wait until krios.codex.open false
state
#expect state krios.codex.open false
close
wait ticks 5

# The world: the formed core from the front.
tp 5.5 201 -3.5 0 0
wait ticks 20
screenshot 16-koios-world
quit
