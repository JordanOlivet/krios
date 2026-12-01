package io.lakio.krios.industry.machine.rig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Quantum Mining Rig's filter (ADR-040): block tags and exact blocks.
 * Empty, the Rig mines everything; otherwise it mines what carries a checked
 * tag or is a checked block, and the rest stays in place (a skipped cell's
 * 1/16 of the time).
 *
 * <p>The terminal edits it through the vanilla menu button channel, no
 * custom packet: a block travels as its registry id (the same on both
 * sides, chunk data relies on it), a tag as its rank among the block tags
 * sorted by name (the client holds the server's tags). The server checks
 * every index it receives.
 */
public final class RigFilter {

    public static final int OP_ADD_BLOCK = 0;
    public static final int OP_REMOVE_BLOCK = 1;
    public static final int OP_ADD_TAG = 2;
    public static final int OP_REMOVE_TAG = 3;
    /** The list of brought-in blocks (kept by the Rig beside the filter, not part of it). */
    public static final int OP_ADD_SAMPLE = 4;
    public static final int OP_REMOVE_SAMPLE = 5;
    private static final int OP_COUNT = 6;

    /** First filter button id, clear of the zone fields ({@link ZoneEditButtons}) and every other button. */
    static final int BASE = 1 << 24;
    /** Ids per operation: indexes up to a million. */
    static final int SPAN = 1 << 20;

    private final Set<TagKey<Block>> tags = new LinkedHashSet<>();
    private final Set<Block> blocks = new LinkedHashSet<>();

    public boolean isEmpty() {
        return tags.isEmpty() && blocks.isEmpty();
    }

    public int size() {
        return tags.size() + blocks.size();
    }

    public Set<TagKey<Block>> tags() {
        return java.util.Collections.unmodifiableSet(tags);
    }

    public Set<Block> blocks() {
        return java.util.Collections.unmodifiableSet(blocks);
    }

    /** Whether the Rig mines this block: everything while the filter is empty. */
    public boolean matches(BlockState state) {
        if (isEmpty() || blocks.contains(state.getBlock())) {
            return true;
        }
        for (TagKey<Block> tag : tags) {
            if (state.is(tag)) {
                return true;
            }
        }
        return false;
    }

    public void clear() {
        tags.clear();
        blocks.clear();
    }

    public boolean add(TagKey<Block> tag) {
        return tags.add(tag);
    }

    public boolean remove(TagKey<Block> tag) {
        return tags.remove(tag);
    }

    public boolean add(Block block) {
        return blocks.add(block);
    }

    public boolean remove(Block block) {
        return blocks.remove(block);
    }

    // --- Buttons ---

    /** The button id of an operation on an index (a block's registry id, a tag's rank). */
    public static int encode(int op, int index) {
        if (op < 0 || op >= OP_COUNT || index < 0 || index >= SPAN) {
            throw new IllegalArgumentException("not a filter button: op " + op + ", index " + index);
        }
        return BASE + op * SPAN + index;
    }

    public static boolean isButton(int id) {
        return id >= BASE && id < BASE + OP_COUNT * SPAN;
    }

    public static int op(int id) {
        return (id - BASE) / SPAN;
    }

    public static int index(int id) {
        return (id - BASE) % SPAN;
    }

    /** Whether a button edits the list of brought-in blocks rather than the filter. */
    public static boolean isSampleButton(int id) {
        return isButton(id) && (op(id) == OP_ADD_SAMPLE || op(id) == OP_REMOVE_SAMPLE);
    }

    /** Every block tag, sorted by name: a tag's rank here is its index on the button channel. */
    public static List<TagKey<Block>> tagIndex() {
        List<TagKey<Block>> all = new ArrayList<>(BuiltInRegistries.BLOCK.getTagNames().toList());
        all.sort(Comparator.comparing(tag -> tag.location().toString()));
        return all;
    }

    /**
     * Applies one filter button.
     *
     * @return true when the filter changed
     */
    public boolean apply(int id) {
        int index = index(id);
        switch (op(id)) {
            case OP_ADD_BLOCK, OP_REMOVE_BLOCK -> {
                if (index >= BuiltInRegistries.BLOCK.size()) {
                    return false;
                }
                Block block = BuiltInRegistries.BLOCK.byId(index);
                return op(id) == OP_ADD_BLOCK ? add(block) : remove(block);
            }
            case OP_ADD_SAMPLE, OP_REMOVE_SAMPLE -> {
                // The list of brought-in blocks is the Rig's, not the filter's.
                return false;
            }
            default -> {
                List<TagKey<Block>> all = tagIndex();
                if (index >= all.size()) {
                    return false;
                }
                TagKey<Block> tag = all.get(index);
                return op(id) == OP_ADD_TAG ? add(tag) : remove(tag);
            }
        }
    }

    // --- Persistence ---

    public void save(CompoundTag tag) {
        ListTag tagList = new ListTag();
        for (TagKey<Block> entry : tags) {
            tagList.add(StringTag.valueOf(entry.location().toString()));
        }
        ListTag blockList = new ListTag();
        for (Block block : blocks) {
            blockList.add(StringTag.valueOf(BuiltInRegistries.BLOCK.getKey(block).toString()));
        }
        tag.put("FilterTags", tagList);
        tag.put("FilterBlocks", blockList);
    }

    /** Reads a saved filter; unknown names (a removed mod) are dropped. */
    public void load(CompoundTag tag) {
        clear();
        for (Tag entry : tag.getList("FilterTags", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getAsString());
            if (id != null) {
                tags.add(TagKey.create(Registries.BLOCK, id));
            }
        }
        for (Tag entry : tag.getList("FilterBlocks", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getAsString());
            if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
                blocks.add(BuiltInRegistries.BLOCK.get(id));
            }
        }
    }
}
