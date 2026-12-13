# Krios: Storage & Logistics, the Storage Console: a formed core, conduits against its shell,
# a chest given as storage, and a console. What it shows, the search, the sort, taking out
# and putting in by every click.
world krios_console_world create 20261213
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
command fill 7 201 5 9 201 5 krios_core:neural_conduit
command setblock 8 202 5 minecraft:chest
command item replace block 8 202 5 container.0 with minecraft:cobblestone 64
command item replace block 8 202 5 container.1 with minecraft:cobblestone 36
command item replace block 8 202 5 container.2 with minecraft:coal 5
command item replace block 8 202 5 container.3 with minecraft:iron_ingot 12
command clear @s
command item replace entity @s hotbar.0 with krios_storage:storage_indexer
command item replace entity @s hotbar.1 with krios_storage:storage_console
command item replace entity @s hotbar.2 with minecraft:redstone 20
wait ticks 40

# The Storage Indexer under the chest, the Storage Console on the next conduit, facing south.
tp 8.5 201 3.2 0 20
wait ticks 15
hotbar 1
use 8 201 5 up
wait ticks 10
hotbar 2
use 9 201 5 north
wait ticks 10

# The console: three kinds, 117 items, the most held first.
hotbar 9
use 9 201 5 north
wait screen
wait ticks 8
wait until krios.title Storage Console
wait until krios.kinds 3
state
#expect state krios.title Storage Console
#expect state krios.kinds 3
#expect state krios.items 117
#expect state krios.sort count
#expect state krios.first cobblestone x100
#expect state krios.voice gui.krios_storage.console.status.ready
screenshot 01-console

# The sort: by name, A to Z.
krios press sort
wait until krios.sort name
state
#expect state krios.first coal x5
krios press sort
wait until krios.sort count

# The search: the field takes the focus, every word must be in the name or the id.
krios press search
type iron
wait until krios.shown 1
state
#expect state krios.search iron
#expect state krios.first iron_ingot x12
screenshot 02-console-search

# A left click takes a stack into the hand, free; a left click with it puts it back.
krios press grid.0
wait until krios.items 105
screen
#expect carried minecraft:iron_ingot x12
krios press grid.0
wait until krios.items 117
screen
#expect carried empty

# A right click takes half a stack.
cursor point grid.0
click right
wait until krios.items 111
screen
#expect carried minecraft:iron_ingot x6
cursor off
krios press grid.0
wait until krios.items 117
# A click in the grid took the focus from the search: the keys go to the game again, so the field is clicked first.
krios press search
key backspace
key backspace
key backspace
key backspace
wait until krios.shown 3

# A shift click on a stack of the inventory puts it in: the redstone of the hotbar's third slot.
slot 29 shift
wait until krios.kinds 4
state
#expect state krios.kinds 4
#expect state krios.items 137
screen
#expect slot 29 empty
# Off the grid before the capture: a tooltip would cover the first entries.
cursor 5 5
wait ticks 2
screenshot 03-console-deposit
cursor off
quit
