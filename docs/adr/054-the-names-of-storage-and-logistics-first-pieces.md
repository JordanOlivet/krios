# ADR-054 — The names of Storage & Logistics' first pieces

**Date**: 2026-12-06 · **Status**: accepted · **Amends**: ADR-021

ADR-050 to ADR-053 and the journal of the design session were written with working names. ADR-021 asks for names that read as advanced technology, chosen by the user, and a registered id cannot change without breaking saves: the naming pass came before any code, with the user, on 2026-12-06.

| Working name | English | French | Id |
|---|---|---|---|
| Exchange Node | Quantum Transceiver | Transcepteur quantique | `krios_storage:quantum_transceiver` |
| Storage Node | Storage Indexer | Indexeur de stockage | `krios_storage:storage_indexer` |
| Terminal (of the storage) | Storage Console | Console de stockage | `krios_storage:storage_console` |
| Energy inlet block | Flux Resonator | Résonateur de flux | `krios_core:flux_resonator` |

- **Quantum Transceiver**: the user's name. A transceiver sends and receives, which are the piece's two modes; "Quantum" recalls the physics KOIOS controls.
- **Storage Indexer**: the piece moves nothing, it makes the content of an inventory known to KOIOS. The user kept "Indexer" and wanted a word before it; none of the more technical ones convinced him, so the plain one stays.
- **Storage Console**: the user's fallback. "Console" is a family: other kinds of console take the word as they come. The same name serves the piece on the conduit and the block of the second wave.
- **Flux Resonator**: the user's mix of two proposals. It replaces "Flux Transducer", accepted first and dropped the same day: a Transducer and a Transceiver on one network (Transducteur and Transcepteur in French) would be mistaken for each other.
- **No new "Neural" name.** The user: the word would become redundant with the items that already carry it (Neural Casing, Neural Conduit).
- The French names of the Storage Indexer, the Storage Console and the Flux Resonator are Claude's, by the rule of the other names; the user saw the French of the Quantum Transceiver only. The ids are final when they are registered.
- Rejected, for the exchange piece: Synapse, Axon Port, Flux Node, Vector Actuator, Dispatch Agent, Transfer Daemon, and the working name. For the storage piece: Memory Link, Neural Cache, Index Node, Tensor Indexer, Memory Mapper, Volume Mount, Perceptron, and Archive, Cache, Lattice or Semantic before "Indexer" (the user also weighed Synaptic Indexer and Inventory Indexer). For the screen: Memory Terminal, Cortex Terminal, Recall Console, Query Console (close, but "not it yet"), Manifest Console, Index Terminal, Prompt Terminal. For the energy block: Flux Transducer, Induction Coupler, Power Intake, Flux Coupler, Flux Assimilator, Flux Rectifier, Resonance Coupler, Flux Normalizer.
