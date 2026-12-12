# Krios client acceptance: what the world shows. Emissive ores by day and by
# night, the Calibrator's overlay, diagnostic screen and blueprint, the KOIOS
# screen side.
world krios_world create 20261124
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
command fill 4 200 3 20 200 3 krios_core:neural_conduit
command setblock 8 200 2 krios_industry:thermal_reactor
command setblock 12 200 2 krios_industry:fractal_grinder
command setblock 16 200 2 krios_industry:chrono_farmer
command setblock 20 200 2 krios_core:flux_resonator
command item replace block 8 200 2 container.0 with minecraft:coal_block 16
command item replace block 12 200 2 container.0 with minecraft:cobblestone 32
# The four ores, and a vanilla ore next to them: it must stay dark at night.
command setblock 20 200 -6 krios_core:chronite_ore
command setblock 21 200 -6 krios_core:deepslate_chronite_ore
command setblock 22 200 -6 krios_core:neurite_ore
command setblock 23 200 -6 krios_core:deepslate_neurite_ore
command setblock 24 200 -6 minecraft:diamond_ore
command clear @s
command give @s krios_core:calibrator
wait ticks 40

tp 22.5 200 -9.5 0 8
wait ticks 20
screenshot 01-ores-day
command time set midnight
wait ticks 40
screenshot 02-ores-night
command time set noon
wait ticks 20

# The Calibrator in hand, aimed at a machine: the face overlay.
hotbar 1
tp 12.5 200 0.2 0 30
wait ticks 20
screenshot 03-calibrator-overlay hud

# The hint on screen (ADR-043). Its place first: the key opens the screen that moves it.
# A run that failed half way may have left it moved or hidden: back to the default.
key h
wait screen
wait ticks 5
krios press hint.reset
krios set hint.shown on
state
#expect state krios.title The Calibrator’s hint
#expect state krios.place top_left,4,4
#expect state krios.shown true
cursor point hint.frame
drag 150 100
state
#expect state krios.place top_left,154,104
# Dropped past the bottom right corner: pushed back inside and tied to that corner.
cursor point hint.frame
drag 600 400
state
#expect state krios.place bottom_right,4,4
screenshot 03b-calibrator-hint-placed
cursor off
krios set hint.shown off
krios press hint.done
wait until krios.open false
wait until krios.hint.enabled false
wait until krios.hint.shown false
state
#expect state krios.open false
#expect state krios.hint.enabled false
#expect state krios.hint.shown false
key h
wait screen
wait ticks 5
krios set hint.shown on
krios press hint.reset
krios press hint.done
wait until krios.hint.shown true
wait until krios.hint.target network_block
wait until krios.hint.subject Fractal Grinder

# The grinder aimed at: its name and the Calibrator's two clicks on a network block.
state
#expect state krios.hint.shown true
#expect state krios.hint.target network_block
#expect state krios.hint.subject Fractal Grinder
#expect state krios.hint.lines Right Button: network diagnostic / Left Shift + Right Button: blueprint here
#expect state krios.hint.left 4
#expect state krios.hint.top 4
screenshot 03c-calibrator-hint-machine hud

# In the off hand, a click goes to the main hand first (the grinder would open its terminal):
# the hint shows for the main hand only.
key f
wait until krios.hint.shown false
state
#expect state krios.hint.shown false
key f
wait until krios.hint.shown true
state
#expect state krios.hint.shown true

# A zone machine: Industry adds the size of its zone.
tp 16.5 200 0.2 0 30
wait until krios.hint.subject Chrono Farmer
wait until krios.hint.lines Zone 9 × 9 × 1 / Right Button: network diagnostic / Left Shift + Right Button: blueprint here
state
#expect state krios.hint.subject Chrono Farmer
#expect state krios.hint.lines Zone 9 × 9 × 1 / Right Button: network diagnostic / Left Shift + Right Button: blueprint here

# The Flux Resonator (ADR-056): one more network block, with its name.
tp 20.5 200 0.2 0 30
wait until krios.hint.subject Flux Resonator
state
#expect state krios.hint.target network_block
#expect state krios.hint.subject Flux Resonator
#expect state krios.hint.lines Right Button: network diagnostic / Left Shift + Right Button: blueprint here
screenshot 03c2-flux-resonator hud

# The sky: the general gestures, and the zones the Calibrator shows.
tp 16.5 200 0.2 0 -80
wait until krios.hint.target none
wait until krios.hint.lines Zones shown: 1 / Right Button on a machine: diagnostic / Left Shift + Right Button on a block: blueprint
state
#expect state krios.hint.target none
#expect state krios.hint.lines Zones shown: 1 / Right Button on a machine: diagnostic / Left Shift + Right Button on a block: blueprint
screenshot 03d-calibrator-hint-idle hud

# The stone floor: a plain block takes the blueprint only.
tp 30.5 200 -6.5 0 60
wait until krios.hint.target plain_block
wait until krios.hint.lines Left Shift + Right Button: blueprint here
state
#expect state krios.hint.target plain_block
#expect state krios.hint.lines Left Shift + Right Button: blueprint here

# A casing of the formed shell stands for the KOIOS core.
tp 8.5 200 5.5 90 0
wait until krios.hint.target koios_core
wait until krios.hint.subject K.O.I.O.S. Core
wait until krios.hint.lines Right Button: network diagnostic / Left Shift + Right Button: the screen on this face
state
#expect state krios.hint.target koios_core
#expect state krios.hint.subject K.O.I.O.S. Core
#expect state krios.hint.lines Right Button: network diagnostic / Left Shift + Right Button: the screen on this face
screenshot 03e-calibrator-hint-koios hud
tp 12.5 200 0.2 0 30
wait ticks 10

# A plain click on a conduit: the diagnostic screen.
use 12 200 3
wait screen
wait ticks 8
screenshot 04-calibrator-diagnostic
close
wait ticks 5

# A sneak-click on the ground: the construction blueprint.
tp 30.5 200 -6.5 0 30
wait ticks 15
hold sneak
wait ticks 6
use 30 199 -4 up
wait ticks 6
release all
tp 30.5 201 -10.5 0 5
wait ticks 20
screenshot 05-blueprint

# A sneak-click on a casing's east face: the core's screen moves to that side.
tp 8.5 200 5.5 90 0
wait ticks 15
hold sneak
wait ticks 6
use 6 201 5 east
wait ticks 6
release all
tp 12.5 201 5.5 90 0
wait ticks 20
screenshot 06-koios-screen-east
quit
