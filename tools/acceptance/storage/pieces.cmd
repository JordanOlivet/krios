# Krios: Storage & Logistics, the screens of the two pieces: a formed core, conduits against
# its shell, a chest to draw from and a chest given as storage.
world krios_storage_world create 20261212
wait ticks 60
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
command fill 7 201 5 12 201 5 krios_core:neural_conduit
command setblock 8 202 5 minecraft:chest
command setblock 11 202 5 minecraft:chest
command item replace block 8 202 5 container.0 with minecraft:cobblestone 32
command clear @s
command item replace entity @s hotbar.0 with krios_storage:quantum_transceiver
command item replace entity @s hotbar.1 with krios_storage:storage_indexer
command item replace entity @s hotbar.2 with minecraft:cobblestone 16
command item replace entity @s hotbar.3 with krios_core:calibrator
wait ticks 40

# The Storage Indexer goes under the second chest, the Quantum Transceiver under the first.
tp 11.5 201 3.2 0 20
wait ticks 15
hotbar 2
use 11 201 5 up
wait ticks 10
tp 8.5 201 3.2 0 20
wait ticks 15
hotbar 1
use 8 201 5 up
wait ticks 10
screenshot 01-pieces-on-the-conduit

# The Transceiver's screen: an output by default, which draws from the chest.
hotbar 9
use 8 201 5 up
wait screen
wait ticks 8
wait until krios.title Quantum Transceiver
state
#expect state krios.title Quantum Transceiver
#expect state krios.mode output
#expect state krios.enabled true
#expect state krios.served Chest
#expect state krios.rate 8
#expect state krios.cost 1
screenshot 02-transceiver-output

# An input with no filter says so.
krios press mode.input
wait until krios.mode input
wait until krios.voice gui.krios_storage.transceiver.status.filter_empty
state
#expect state krios.mode input
#expect state krios.working false
screenshot 03-transceiver-input-no-filter

# A filter line takes a copy of the stack in hand, and the hand keeps its stack.
cursor slot 38
click
wait ticks 3
screen
#expect carried minecraft:cobblestone x16
# The empty line under the cursor says both clicks, with a stack in hand too.
cursor point filter.0
wait until krios.filterHint set,to_identical
screenshot 03b-filter-hint-empty-line
krios press filter.0
wait until krios.filter cobblestone
state
#expect state krios.filter cobblestone
screen
#expect carried minecraft:cobblestone x16
cursor slot 38
click
wait ticks 3
cursor off
screenshot 04-transceiver-input-filter

# The right button switches the line to "identical": a cyan border and the "=" mark. Again, and it is back.
# The line's tooltip says what it takes and the click that changes it.
cursor point filter.0
wait until krios.filterHint takes_kind,to_identical
screenshot 04a-filter-hint-kind
click right
wait until krios.filter cobblestone=
wait until krios.filterHint takes_identical,to_kind
state
#expect state krios.filter cobblestone=
#expect state krios.filterHint takes_identical,to_kind
screenshot 04c-filter-hint-identical
# Off the line before the capture: its tooltip would cover the mark's legend.
cursor 5 5
wait ticks 2
screenshot 04b-transceiver-filter-identical
cursor point filter.0
click right
wait until krios.filter cobblestone
cursor off

# OFF, then back to an output switched on.
krios press enabled
wait until krios.enabled false
wait until krios.voice gui.krios_storage.transceiver.status.off
screenshot 05-transceiver-off
krios press enabled
wait until krios.enabled true
krios press filter.0
wait ticks 10
krios press mode.output
wait until krios.mode output
close
wait ticks 5

# The Indexer's screen: the chest it gives fills with what the output drew.
tp 11.5 201 3.2 0 20
wait ticks 15
use 11 201 5 up
wait screen
wait ticks 8
wait until krios.title Storage Indexer
wait until 20 krios.kinds 1
state
#expect state krios.title Storage Indexer
#expect state krios.served Chest
#expect state krios.priority 0
#expect state krios.kinds 1
#expect state krios.voice gui.krios_storage.indexer.status.catch_all
krios press priority.raise
wait until krios.priority 1
screenshot 06-indexer
close
wait ticks 5

# The Calibrator aimed at the Transceiver: what the piece says, then its two clicks.
tp 8.5 200 3.2 0 -9
wait ticks 15
hotbar 4
wait until krios.hint.target conduit_piece
state
#expect state krios.hint.target conduit_piece
#expect state krios.hint.subject Quantum Transceiver
screenshot 07-calibrator-hint-piece hud
quit
