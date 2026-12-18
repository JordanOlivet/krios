---
name: minecraft-saved-world-migration
description: Use when renaming a saved NBT field in a world save.
category: minecraft-modding
---

# Saved world migration

Rename a saved NBT field only in a copy of the world, with `scripts/rename_nbt_field.py`, and read the copy back before any run loads it. The original save is never edited.

1. Copy the world folder to the scratchpad. Close the game or server that holds `session.lock` first, and delete the lock in the copy only.
2. Run `uv run python scripts/rename_nbt_field.py <copy> <old field> <new field>`. It renames the TAG_Byte header of that field in every chunk that carries it, and stops on a chunk that would grow past its sectors.
3. Read the copy back and count the blocks that now carry the new name; the count must match the number of devices expected.
4. A rename keeps the value. When the new name also flips the meaning of the value, the rename alone is wrong: decide the value per device and say so in the journal.
5. Released saves are covered by the server tool's upgrade targets (CLAUDE.md, test levels); the copy checks one dev world only.

Script: `scripts/rename_nbt_field.py`.
