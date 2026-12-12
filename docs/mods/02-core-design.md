# Krios: Core — design

*Settled at the ecosystem design session of 2026-10-01 (ADR-018/019). Extracted to `mods/core` on 2026-11-22, before the first public release (ADR-028, which records what moved and how the builds are linked).*

## What it is

The ecosystem's spine, as a standalone **content mod** (`krios_core`, display name "Krios: Core"): everything every Krios mod needs to speak the same language — the network, KOIOS, the face contracts, the diagnostic tooling and the signature materials. Hard dependency of every content mod, auto-resolved by launchers; never a gameplay destination on its own (its recipes may be provided by the content mods' datapacks — core does not have to be playable alone).

## Owns (ADR-018)

- **Network engine**: graph, components, conductors, controllers, energy pooling interfaces (`EnergyPort`/`EnergySink`), scheduled wake-ups (ADR-017). Never persisted, event-driven, no balance (ADR-013 rules carry over as core's own charter).
- **KOIOS**: the core multiblock (casings, FORMED shell behavior, screen side), data component persistence, XP/levels/tiers, the breakthrough ritual + compute chip, diversity window, the AI head BER and its block events, `/koios` command subtree.
- **Face-config system**: `FaceConfig`/`FlowPorts`, contact auto-config, the symmetric-pair hint, the manual-contract doctrine ("what the player wrote on a face is what anyone gets").
- **Neural Conduit** — the pure-connectivity backbone ~~(energy + data, forever; the transport-capable cable is krios_storage's)~~. *Revised 2026-12-05 (ADR-050)*: it is the only cable of the ecosystem, at the user's call. Every use rides it through pieces mounted on its faces, and Core owns that mechanism; a conduit without a piece keeps no block entity.
- **Built with Storage & Logistics' first wave** (ADR-050, ADR-053): the piece mechanism of the conduit (ADR-055); the Flux Resonator, the inlet of other mods' energy (FE, TRE); the miniature generator of the KOIOS core; and `energy_conversion`, the server setting of the conversion rate (ADR-056).
- **Calibrator** (in-world overlay + future diagnostic UI) and the **blueprint/projection system**.
- **Chronite/Neurite ores**, their materials and worldgen (`c:` tags kept, ADR-008); since ADR-049 also **Atlasium** and **Hyperion**, the ores of the coming mods, generated ahead of them.
- **Codex framework** (entries contributed per mod), the ADR-014 UI chrome, command roots infrastructure (ADR-016) and the config infrastructure (ADR-015 + the ADR-019 layered difficulty).

## The inter-mod contract (plain Java API, hard dep)

A content mod can: report operations `(key, count, baseXP)` to its network's controller; read the controller's level and its own effective tier (min rule); declare flow ports and face config; implement energy port/sink; schedule wake-ups. The progression curve, diversity math and difficulty multipliers live in core (ADR-019); per-operation XP values and machine rates stay in each mod — core never carries content balance.

## Progression spine

KOIOS tiers gate the whole ecosystem: each mod hangs its content on core tiers ~~(storage's cable transport = core tier 2 unlock)~~. *Revised 2026-12-05 (ADR-052)*: logistics opens at tier 1, since a base with no Krios machine has no source of XP; a formed core is required, and its tier sets the rate of a Node. "Tiers ship as complete slices" applies per mod, aligned on the shared skeleton.

## Extraction plan (done 2026-11-22, ahead of the trigger below — ADR-028)

1. Finish Industry's tier-2 queue (solar, Mk II modules, energy module, Codex rename + Progression entry, numbers pass).
2. Bootstrap `mods/core` from `templates/multiloader`; move `network/`, `koios/`, faces, conduit, Calibrator, blueprint, ores/worldgen, UI chrome; Gradle composite build (`includeBuild`) links industry → core; CI thin caller; tags `core/v0.1.0`.
3. Accepted: KOIOS content namespace change (`krios_industry:*` → `krios_core:*`), pre-release test worlds break.
4. Then krios_storage v0 ~~on the consigned brief (industry design doc, revision 2026-10-01)~~. *Revised 2026-12-05*: on its own design, `03-storage-design.md`, which replaces the brief.

## Open questions

Answered at extraction (ADR-028): the Codex takes code contributions (`CodexEntries`), the Calibrator stays one tool, the display name is "Krios: Core". Still open:

- Exact API shapes (interfaces vs service lookups) — decided against real consumer code, per the ADR-013 philosophy.
- Codex framework form (data-driven entries vs code contributions).
- Whether the Calibrator stays one tool or splits per-mod overlays.
- Display-name bikeshed: "Krios: Core" vs a diegetic name.
