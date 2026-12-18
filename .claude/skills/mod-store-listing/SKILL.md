---
name: mod-store-listing
description: Use when writing or pushing a Krios store listing or icon.
category: workflow
---

# Mod store listing

The repo files under `docs/listing/` (one description and one summary per mod, plus the icon PNGs) are the source. The store pages are copies: after any push, read the page back and compare it with the repo file.

1. Describe only what the shipped version does (check `docs/STATUS.md`, the journal and the in-game Codex), never planned features. Check each feature claim against the code path a player reaches, not against the design doc or the ADR: a planned mechanic may have shipped differently, and the user corrects such claims. Shipped means merged to `main` and released: a feature still on an open PR (the journal names it, e.g. "pull request #12") is not shipped, so its listing text waits for the merge.
2. The first mention of KOIOS on each page (description, summary, root `README.md`) is followed by its expansion in parentheses: K.O.I.O.S. (Kernel for Optimized Industrial Operations & Synthesis). The source is `docs/VISION.md`.
3. Modrinth: `uv run docs/listing/modrinth.py <core|industry> <subcommand>`. The token lives in `local.properties`. `push-icon <png>` sends a 512×512 PNG, and the page then reads `status: processing` until Modrinth finishes. Use `show` to read back. A project still in `draft` answers 404 on its `/project/{id}/version` list: read its version ids from the `versions` field of the project page, then each version by id. With the token, a draft's version may still answer 404: report it as not readable, and let the body and summary comparison carry the proof. `modrinth.call` returns a `(status, body)` tuple: unpack it before reading the fields. The public API is the second proof: `https://api.modrinth.com/v2/project/krios-<mod>` returns `body` and `description` (the summary); compare each, stripped at both ends, with `docs/listing/<mod>/description.md` and `summary.txt`. The HTTP 204 of a push only says the write was accepted. Show the text to the user first and push only what the user validated: Modrinth keeps the last body pushed.
4. CurseForge has no script here. Give the user the PNG and text paths to upload by hand.
5. Listing text is documentation, so it goes straight to `main` (see the project CLAUDE.md git rules).
6. Pages ship without gallery pictures until the user supplies them from his own modpack play. Do not generate or screenshot gallery images on your own.
7. Icons: push the current drafts to Modrinth at once. The user polishes them in Aseprite, uploads the 512×512 PNG to CurseForge by hand, and a polished icon reaches the jars through a pull request, then a new `push-icon`.
8. Pages and the root README name no mod version: the number goes stale at the next release. Write "first versions" or nothing. A requirement line ("Core 0.2.0 or newer") follows the dependency's version. When a feature ships, move it out of the "not there yet" list in the same edit.
9. A mod with no release yet still gets its page text at project creation, because the stores ask for one. The text says what the mod is for, with no feature claim; the project stays unlisted, and the text is brought to step 1 at its first release. When the user accepts a text "for now", commit it, and send nothing to a store until he asks.
10. A change to one mod's page that names another mod (a requirement, a sibling, a feature the other mod now provides) lands on that mod's page in the same edit: Core's page named no Storage until the Storage text was written.
11. A `summary.txt` is at most 256 characters. The script that writes it asserts the length before the file is written, and the length is reported in the run.
12. A new mod's store IDs are recorded as repository variables for the release workflow (`<MOD>_CURSEFORGE_ID`, `<MOD>_MODRINTH_ID`), not in a tracked file.
