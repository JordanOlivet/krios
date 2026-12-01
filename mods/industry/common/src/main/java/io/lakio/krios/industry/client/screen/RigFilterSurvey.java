package io.lakio.krios.industry.client.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import io.lakio.krios.industry.machine.rig.MiningZone;
import net.minecraft.Util;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * The survey of a Rig's zone (ADR-040): the blocks present in the zone's
 * chunks the client holds, read from each chunk section's palette (each
 * 16^3 section knows its distinct blocks), not cell by cell. A section the
 * zone only crosses counts whole. Read a few sections per frame within a
 * small time budget, so the largest zone does not hitch the game. Client
 * only; nothing travels.
 */
final class RigFilterSurvey {

    private static final long BUDGET_NANOS = 3_000_000L;

    private final MiningZone zone;
    private final List<long[]> sections = new ArrayList<>();
    private int next;
    private int chunksLoaded;
    private final int chunks;
    private final Map<Block, Integer> counts = new HashMap<>();

    RigFilterSurvey(ClientLevel level, MiningZone zone) {
        this.zone = zone;
        int total = 0;
        int loaded = 0;
        int bottom = level.getSectionIndex(Math.max(level.getMinBuildHeight(), zone.minY()));
        int top = level.getSectionIndex(Math.min(level.getMaxBuildHeight() - 1, zone.maxY()));
        for (int cz = zone.minZ() >> 4; cz <= zone.maxZ() >> 4; cz++) {
            for (int cx = zone.minX() >> 4; cx <= zone.maxX() >> 4; cx++) {
                total++;
                if (level.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk) {
                    loaded++;
                    for (int section = bottom; section <= top; section++) {
                        sections.add(new long[] {cx, cz, section});
                    }
                }
            }
        }
        chunks = total;
        chunksLoaded = loaded;
    }

    boolean done() {
        return next >= sections.size();
    }

    /** Share read, permille. */
    int progressPermille() {
        return sections.isEmpty() ? 1000 : next * 1000 / sections.size();
    }

    int chunksLoaded() {
        return chunksLoaded;
    }

    int chunks() {
        return chunks;
    }

    MiningZone zone() {
        return zone;
    }

    /** Reads sections until the frame's budget is spent. */
    void step(ClientLevel level) {
        long start = Util.getNanos();
        while (!done() && Util.getNanos() - start < BUDGET_NANOS) {
            long[] at = sections.get(next++);
            if (!(level.getChunk((int) at[0], (int) at[1], ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
                continue;
            }
            LevelChunkSection section = chunk.getSection((int) at[2]);
            if (section.hasOnlyAir()) {
                continue;
            }
            section.getStates().count((BlockState state, int count) -> {
                if (!state.isAir()) {
                    counts.merge(state.getBlock(), count, Integer::sum);
                }
            });
        }
    }

    /** Blocks found, by kind, with their count in the sections read. */
    Map<Block, Integer> counts() {
        return counts;
    }

    // --- The tree ---

    /** One line of the tree: a tag or a block, its depth, its children. */
    record Node(String key, TagKey<Block> tag, Block block, int depth, List<Node> children) {

        boolean isTag() {
            return tag != null;
        }
    }

    /**
     * The tree of what was found: the tags the blocks carry, the {@code c:}
     * namespace first, then the others by name; a tag holds the tags whose
     * path continues its own ({@code c:ores} holds {@code c:ores/iron}), then
     * the blocks found that carry it. Blocks with no tag close the list.
     */
    static List<Node> tree(Iterable<Block> found) {
        Map<TagKey<Block>, List<Block>> byTag = new TreeMap<>(TAG_ORDER);
        List<Block> untagged = new ArrayList<>();
        for (Block block : found) {
            boolean tagged = false;
            for (TagKey<Block> tag : block.builtInRegistryHolder().tags().toList()) {
                byTag.computeIfAbsent(tag, t -> new ArrayList<>()).add(block);
                tagged = true;
            }
            if (!tagged) {
                untagged.add(block);
            }
        }
        // A tag's parent: the nearest tag found whose path is a prefix of its own.
        Map<TagKey<Block>, List<TagKey<Block>>> subTags = new LinkedHashMap<>();
        List<TagKey<Block>> roots = new ArrayList<>();
        for (TagKey<Block> tag : byTag.keySet()) {
            TagKey<Block> parent = parentOf(tag, byTag);
            if (parent == null) {
                roots.add(tag);
            } else {
                subTags.computeIfAbsent(parent, t -> new ArrayList<>()).add(tag);
            }
        }
        List<Node> nodes = new ArrayList<>();
        for (TagKey<Block> root : roots) {
            nodes.add(tagNode(root, 0, byTag, subTags));
        }
        untagged.sort(BLOCK_ORDER);
        for (Block block : untagged) {
            nodes.add(blockNode(block, 0));
        }
        return nodes;
    }

    private static TagKey<Block> parentOf(TagKey<Block> tag, Map<TagKey<Block>, List<Block>> found) {
        String path = tag.location().getPath();
        int cut = path.lastIndexOf('/');
        while (cut > 0) {
            path = path.substring(0, cut);
            TagKey<Block> candidate = TagKey.create(tag.registry(),
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(tag.location().getNamespace(), path));
            if (found.containsKey(candidate)) {
                return candidate;
            }
            cut = path.lastIndexOf('/');
        }
        return null;
    }

    private static Node tagNode(TagKey<Block> tag, int depth, Map<TagKey<Block>, List<Block>> byTag,
            Map<TagKey<Block>, List<TagKey<Block>>> subTags) {
        List<Node> children = new ArrayList<>();
        for (TagKey<Block> sub : subTags.getOrDefault(tag, List.of())) {
            children.add(tagNode(sub, depth + 1, byTag, subTags));
        }
        List<Block> blocks = new ArrayList<>(byTag.get(tag));
        blocks.sort(BLOCK_ORDER);
        for (Block block : blocks) {
            children.add(blockNode(block, depth + 1));
        }
        return new Node(tagKey(tag), tag, null, depth, children);
    }

    static Node blockNode(Block block, int depth) {
        return new Node(blockKey(block), null, block, depth, List.of());
    }

    static String tagKey(TagKey<Block> tag) {
        return "tag." + tag.location();
    }

    static String blockKey(Block block) {
        return "block." + BuiltInRegistries.BLOCK.getKey(block);
    }

    /** The {@code c:} namespace first, then by namespace, then by path. */
    static final Comparator<TagKey<Block>> TAG_ORDER = Comparator
            .<TagKey<Block>>comparingInt(tag -> tag.location().getNamespace().equals("c") ? 0 : 1)
            .thenComparing(tag -> tag.location().getNamespace())
            .thenComparing(tag -> tag.location().getPath());

    static final Comparator<Block> BLOCK_ORDER = Comparator.comparing(
            block -> BuiltInRegistries.BLOCK.getKey(block).toString());
}
