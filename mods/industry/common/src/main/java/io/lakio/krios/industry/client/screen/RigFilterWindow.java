package io.lakio.krios.industry.client.screen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

import io.lakio.krios.core.client.screen.KriosTerminalScreen;
import io.lakio.krios.industry.Constants;
import io.lakio.krios.industry.IndustryBalance;
import io.lakio.krios.industry.machine.rig.MiningZone;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigBlockEntity;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigMenu;
import io.lakio.krios.industry.machine.rig.RigFilter;
import io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.lwjgl.glfw.GLFW;

/**
 * The Quantum Mining Rig's filter window (ADR-040; mockup 2026-12-01,
 * reworked after the play test the same day): an overlay of the Codex's size
 * with two views. <b>Survey</b> shows the tree of what the zone holds
 * ({@link RigFilterSurvey}): tags, their sub-tags, the blocks found; every
 * line is checked or unchecked on the spot. <b>Checked</b> lists the filter
 * flat, each line unchecked there, with whether the survey found it.
 *
 * <p>Blocks the survey cannot see are brought in: a click on a block of the
 * read-only inventory grid under the tree, a block dragged from JEI or EMI
 * onto the list, or a block in hand put down on it. Nothing moves. Each
 * brought-in block heads the tree in amber, folded but for the newest, and
 * unfolds into itself and its tags, nothing checked; its cross takes it out
 * of the list, what was checked stays. The list is the Rig's (saved, shared,
 * 100 blocks at most), edited through the same buttons as the filter.
 * Blocks that drop nothing are named in amber. Nothing is typed.
 */
final class RigFilterWindow {

    static final int W = 320;
    static final int H = 246;
    private static final int HEADER_H = 18;
    private static final int TAB_SURVEY_X = 120;
    private static final int TAB_SURVEY_W = 46;
    private static final int TAB_CHECKED_X = 170;
    private static final int TAB_CHECKED_W = 70;
    private static final int BAR_Y = 24;
    private static final int SURVEY_X = 6;
    private static final int SURVEY_W = 50;
    private static final int VIEW_X = 6;
    private static final int VIEW_Y = 42;
    private static final int VIEW_W = 302;
    private static final int VIEW_H = 142;
    private static final int ROW_H = 11;
    /** The scrollbar, right of the list: 4 px drawn, 2 px more each side to catch. */
    private static final int BAR_X = 310;
    private static final int DIVIDER_Y = 188;
    /** The read-only inventory grid: 12 px cells, three rows, then the hotbar. */
    private static final int GRID_X = 6;
    private static final int GRID_Y = 192;
    private static final int CELL = 12;
    private static final int HOTBAR_GAP = 2;
    private static final int SIDE_X = 122;
    private static final int WARN_Y = 192;
    private static final int COUNT_Y = 214;
    private static final int EMPTY_Y = 224;
    private static final int CLEAR_X = 224;
    private static final int CLEAR_Y = 230;
    private static final int CLEAR_W = 90;
    private static final int CLEAR_H = 12;
    private static final int BOX = 8;
    private static final int CROSS_W = 10;
    private static final int AMBER = 0xFFFFB03A;

    /** Blocks the zone's survey flags in amber: they drop nothing and never come back. */
    static final TagKey<Block> NO_DROP = TagKey.create(Registries.BLOCK, Constants.id("mining_rig_no_drop"));

    private enum View { SURVEY, CHECKED }

    /**
     * A line on screen: a node of the tree, or a brought-in block's head line
     * ({@code sample} set, {@code node} null).
     */
    private record Row(String key, RigFilterSurvey.Node node, Block sample, int depth, Component label) {
    }

    private final QuantumMiningRigMenu menu;
    private final IntConsumer button;

    private boolean open;
    private View view = View.SURVEY;
    private RigFilterSurvey survey;
    private List<RigFilterSurvey.Node> tree = List.of();
    private boolean treeBuilt;
    private final Set<String> expanded = new HashSet<>();
    /** The newest brought-in block seen, so the next newest arrives unfolded. */
    private Block newestSeen;
    private int scroll;
    /** Where the scrollbar's thumb was caught, from its top; -1 while it is not held. */
    private int grab = -1;
    private final Map<TagKey<Block>, Integer> tagRanks = new HashMap<>();

    RigFilterWindow(QuantumMiningRigMenu menu, IntConsumer button) {
        this.menu = menu;
        this.button = button;
    }

    boolean isOpen() {
        return open;
    }

    void open() {
        if (open) {
            return;
        }
        open = true;
        view = View.SURVEY;
        scroll = 0;
        tagRanks.clear();
        List<TagKey<Block>> index = RigFilter.tagIndex();
        for (int i = 0; i < index.size(); i++) {
            tagRanks.put(index.get(i), i);
        }
        List<Block> samples = samples();
        newestSeen = samples.isEmpty() ? null : samples.get(0);
        startSurvey();
    }

    void close() {
        open = false;
        grab = -1;
        survey = null;
    }

    private void startSurvey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        BlockPos machine = menu.machinePos();
        Direction back = mc.level.getBlockEntity(machine) instanceof ZoneMachineBlockEntity zone
                ? zone.zoneDirection() : Direction.NORTH;
        survey = new RigFilterSurvey(mc.level, MiningZone.of(machine, back, menu.extents()));
        treeBuilt = false;
    }

    private QuantumMiningRigBlockEntity rig() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getBlockEntity(menu.machinePos()) instanceof QuantumMiningRigBlockEntity rig
                ? rig : null;
    }

    /** The filter as the client last received it (the Rig's update tag). */
    private RigFilter filter() {
        QuantumMiningRigBlockEntity rig = rig();
        return rig != null ? rig.filter() : new RigFilter();
    }

    /** The brought-in blocks as the client last received them, newest first. */
    private List<Block> samples() {
        QuantumMiningRigBlockEntity rig = rig();
        return rig != null ? rig.samples() : List.of();
    }

    // --- Bringing blocks in ---

    /** The area a block is put down on: the list. Screen space; null while closed. */
    Rect2i dropArea(int screenW, int screenH) {
        if (!open) {
            return null;
        }
        return new Rect2i(panelX(screenW) + VIEW_X, panelY(screenH) + VIEW_Y, VIEW_W, VIEW_H);
    }

    /** A stack brought onto the list (inventory, recipe viewer, hand): its block joins the list. */
    boolean bringIn(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        Block block = blockItem.getBlock();
        List<Block> samples = samples();
        if (!samples.contains(block) && samples.size() >= IndustryBalance.RIG_MAX_SAMPLES) {
            return false;
        }
        button.accept(RigFilter.encode(RigFilter.OP_ADD_SAMPLE, BuiltInRegistries.BLOCK.getId(block)));
        // Already there: it moves up, and opens.
        expanded.add(sampleKey(block));
        view = View.SURVEY;
        scroll = 0;
        return true;
    }

    private static String sampleKey(Block block) {
        return "sample." + BuiltInRegistries.BLOCK.getKey(block);
    }

    /** The newest brought-in block arrives unfolded. */
    private void followSamples() {
        List<Block> samples = samples();
        Block newest = samples.isEmpty() ? null : samples.get(0);
        if (newest != null && newest != newestSeen) {
            expanded.add(sampleKey(newest));
        }
        newestSeen = newest;
    }

    // --- Rows ---

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        if (view == View.CHECKED) {
            RigFilter filter = filter();
            List<TagKey<Block>> tags = new ArrayList<>(filter.tags());
            tags.sort(RigFilterSurvey.TAG_ORDER);
            for (TagKey<Block> tag : tags) {
                rows.add(tagRow(tag, 0));
            }
            List<Block> blocks = new ArrayList<>(filter.blocks());
            blocks.sort(RigFilterSurvey.BLOCK_ORDER);
            for (Block block : blocks) {
                rows.add(new Row(RigFilterSurvey.blockKey(block), RigFilterSurvey.blockNode(block, 0), null, 0,
                        block.getName()));
            }
            return rows;
        }
        for (Block sample : samples()) {
            rows.add(new Row(sampleKey(sample), null, sample, 0, sample.getName()));
            if (expanded.contains(sampleKey(sample))) {
                rows.add(new Row(RigFilterSurvey.blockKey(sample), RigFilterSurvey.blockNode(sample, 1), null, 1,
                        Component.translatable("gui.krios_industry.rig_filter.this_block", sample.getName())));
                List<TagKey<Block>> tags = new ArrayList<>(sample.builtInRegistryHolder().tags().toList());
                tags.sort(RigFilterSurvey.TAG_ORDER);
                for (TagKey<Block> tag : tags) {
                    rows.add(tagRow(tag, 1));
                }
            }
        }
        for (RigFilterSurvey.Node node : tree) {
            flatten(node, rows);
        }
        return rows;
    }

    private static Row tagRow(TagKey<Block> tag, int depth) {
        return new Row(RigFilterSurvey.tagKey(tag),
                new RigFilterSurvey.Node(RigFilterSurvey.tagKey(tag), tag, null, depth, List.of()), null, depth,
                Component.literal(tag.location().toString()));
    }

    private void flatten(RigFilterSurvey.Node node, List<Row> rows) {
        Component label = node.isTag() ? Component.literal(node.tag().location().toString()) : node.block().getName();
        rows.add(new Row(node.key(), node, null, node.depth(), label));
        if (node.isTag() && expanded.contains(node.key())) {
            for (RigFilterSurvey.Node child : node.children()) {
                flatten(child, rows);
            }
        }
    }

    private enum Check { NONE, PARTIAL, CHECKED }

    private Check checkOf(RigFilterSurvey.Node node, RigFilter filter) {
        if (node.isTag()) {
            if (filter.tags().contains(node.tag())) {
                return Check.CHECKED;
            }
            for (RigFilterSurvey.Node child : node.children()) {
                if (checkOf(child, filter) != Check.NONE) {
                    return Check.PARTIAL;
                }
            }
            return Check.NONE;
        }
        return filter.blocks().contains(node.block()) ? Check.CHECKED : Check.NONE;
    }

    private void toggle(RigFilterSurvey.Node node) {
        RigFilter filter = filter();
        if (node.isTag()) {
            Integer rank = tagRanks.get(node.tag());
            if (rank != null) {
                boolean on = filter.tags().contains(node.tag());
                button.accept(RigFilter.encode(on ? RigFilter.OP_REMOVE_TAG : RigFilter.OP_ADD_TAG, rank));
            }
        } else {
            boolean on = filter.blocks().contains(node.block());
            button.accept(RigFilter.encode(on ? RigFilter.OP_REMOVE_BLOCK : RigFilter.OP_ADD_BLOCK,
                    BuiltInRegistries.BLOCK.getId(node.block())));
        }
    }

    // --- Geometry ---

    private static int panelX(int screenW) {
        return (screenW - W) / 2;
    }

    private static int panelY(int screenH) {
        return (screenH - H) / 2;
    }

    /** The window's own frame, border included: what recipe viewers keep their panels off. */
    static Rect2i frame(int screenW, int screenH) {
        return new Rect2i(panelX(screenW) - 2, panelY(screenH) - 2, W + 4, H + 4);
    }

    private static boolean in(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private int maxScroll(int rowCount) {
        return Math.max(0, rowCount * ROW_H + 4 - VIEW_H);
    }

    private static int thumbHeight(int rowCount) {
        return Math.max(12, VIEW_H * VIEW_H / (rowCount * ROW_H + 4));
    }

    private int thumbY(int py, int rowCount) {
        int max = maxScroll(rowCount);
        return py + VIEW_Y + (max == 0 ? 0 : (VIEW_H - thumbHeight(rowCount)) * scroll / max);
    }

    /** Scrolls so the thumb's top sits at {@code top} (screen space), as far as the list goes. */
    private void scrollToThumb(int py, int rowCount, double top) {
        int travel = VIEW_H - thumbHeight(rowCount);
        if (travel <= 0) {
            return;
        }
        double at = (top - (py + VIEW_Y)) / travel;
        scroll = (int) Math.round(Math.max(0, Math.min(1, at)) * maxScroll(rowCount));
    }

    private int rowY(int py, int index) {
        return py + VIEW_Y + 2 + index * ROW_H - scroll;
    }

    private boolean rowVisible(int py, int index) {
        int y = rowY(py, index);
        return y >= py + VIEW_Y && y + ROW_H - 2 <= py + VIEW_Y + VIEW_H;
    }

    private static int boxX(int px, Row row) {
        return px + VIEW_X + 4 + row.depth() * 12;
    }

    /** Inventory index of a grid cell: three rows of the main inventory, then the hotbar. */
    private static int inventoryIndex(int row, int column) {
        return row < 3 ? 9 + row * 9 + column : column;
    }

    private static int cellX(int px, int column) {
        return px + GRID_X + column * CELL;
    }

    private static int cellY(int py, int row) {
        return py + GRID_Y + row * CELL + (row == 3 ? HOTBAR_GAP : 0);
    }

    // --- Render ---

    /**
     * Draws the window. Only {@code dimAreas} (the terminal and its annexes)
     * are dimmed behind it, not the whole screen: a recipe viewer's list
     * beside them stays readable, to drag a block from it.
     */
    void render(GuiGraphics gui, Font font, int screenW, int screenH, List<Rect2i> dimAreas, int mouseX,
            int mouseY) {
        if (!open) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (survey != null && mc.level != null && !survey.done()) {
            survey.step(mc.level);
        }
        if (survey != null && survey.done() && !treeBuilt) {
            tree = RigFilterSurvey.tree(survey.counts().keySet());
            treeBuilt = true;
        }
        followSamples();
        int px = panelX(screenW);
        int py = panelY(screenH);
        gui.pose().pushPose();
        // Above the slots' count text (z 300), as the zone map.
        gui.pose().translate(0, 0, 400);
        for (Rect2i area : dimAreas) {
            gui.fill(area.getX(), area.getY(), area.getX() + area.getWidth(), area.getY() + area.getHeight(),
                    0xB0000000);
        }
        gui.fill(px - 2, py - 2, px + W + 2, py + H + 2, 0xFF0A6E87);
        gui.fill(px - 1, py - 1, px + W + 1, py + H + 1, 0xFF0C0E13);
        gui.fill(px, py, px + W, py + H, 0xFF10141B);
        gui.fill(px, py, px + W, py + HEADER_H, 0xFF1B202A);
        gui.fill(px, py + HEADER_H, px + W, py + HEADER_H + 1, 0xFF0A6E87);
        gui.drawString(font, Component.translatable("gui.krios_industry.rig_filter.title"), px + 8, py + 5,
                0xFF31D8FF, false);
        RigFilter filter = filter();
        tab(gui, font, px + TAB_SURVEY_X, py + 3, TAB_SURVEY_W, view == View.SURVEY,
                Component.translatable("gui.krios_industry.rig_filter.view_survey"));
        tab(gui, font, px + TAB_CHECKED_X, py + 3, TAB_CHECKED_W, view == View.CHECKED,
                Component.translatable("gui.krios_industry.rig_filter.view_checked", filter.size()));
        boolean closeHover = in(mouseX, mouseY, px + W - 16, py + 3, 12, 12);
        gui.fill(px + W - 16, py + 3, px + W - 4, py + 15, closeHover ? 0xFF6B2F2F : 0xFF262B35);
        gui.drawCenteredString(font, "X", px + W - 10, py + 5, 0xFFE8EAF0);

        // The survey bar, and how blocks come in.
        int bx = px + SURVEY_X;
        int by = py + BAR_Y;
        boolean surveyHover = in(mouseX, mouseY, bx, by, SURVEY_W, 12);
        gui.fill(bx, by, bx + SURVEY_W, by + 12, 0xFF0A6E87);
        gui.fill(bx + 1, by + 1, bx + SURVEY_W - 1, by + 11, surveyHover ? 0xFF1B3A44 : 0xFF262B35);
        gui.drawCenteredString(font, Component.translatable("gui.krios_industry.rig_filter.survey"),
                bx + SURVEY_W / 2, by + 2, 0xFF31D8FF);
        Component status = survey == null ? Component.empty()
                : !survey.done() ? Component.translatable("gui.krios_industry.rig_filter.surveying",
                        survey.progressPermille() / 10)
                        : Component.translatable("gui.krios_industry.rig_filter.chunks", survey.chunksLoaded(),
                                survey.chunks());
        gui.drawString(font, status, bx + SURVEY_W + 6, by + 2, 0xFFA9AFBD, false);
        List<Block> samples = samples();
        Component hint = samples.size() >= IndustryBalance.RIG_MAX_SAMPLES
                ? Component.translatable("gui.krios_industry.rig_filter.list_full", IndustryBalance.RIG_MAX_SAMPLES)
                : Component.translatable("gui.krios_industry.rig_filter.list_hint");
        gui.drawString(font, hint, px + W - 6 - font.width(hint), by + 2,
                samples.size() >= IndustryBalance.RIG_MAX_SAMPLES ? AMBER : 0xFFA9AFBD, false);

        // The list.
        int vx = px + VIEW_X;
        int vy = py + VIEW_Y;
        boolean dropping = !menu.getCarried().isEmpty() && in(mouseX, mouseY, vx, vy, VIEW_W, VIEW_H);
        gui.fill(vx - 1, vy - 1, vx + VIEW_W + 1, vy + VIEW_H + 1, dropping ? AMBER : 0xFF0C0E13);
        gui.fill(vx, vy, vx + VIEW_W, vy + VIEW_H, 0xFF12151B);
        List<Row> rows = rows();
        scroll = Math.min(scroll, maxScroll(rows.size()));
        Component tooltip = null;
        gui.enableScissor(vx, vy, vx + VIEW_W, vy + VIEW_H);
        for (int i = 0; i < rows.size(); i++) {
            int y = rowY(py, i);
            if (y + ROW_H < vy || y > vy + VIEW_H) {
                continue;
            }
            Component hover = renderRow(gui, font, px, y, rows.get(i), filter, mouseX, mouseY);
            if (hover != null) {
                tooltip = hover;
            }
        }
        if (rows.isEmpty()) {
            Component empty = view == View.CHECKED
                    ? Component.translatable("gui.krios_industry.rig_filter.none_checked")
                    : survey != null && survey.done()
                            ? Component.translatable("gui.krios_industry.rig_filter.nothing_found")
                            : Component.empty();
            gui.drawString(font, empty, vx + 4, vy + 4, 0xFFA9AFBD, false);
        }
        gui.disableScissor();
        gui.fill(px + BAR_X, vy, px + BAR_X + 4, vy + VIEW_H, 0xFF1B202A);
        if (maxScroll(rows.size()) > 0) {
            int thumb = thumbHeight(rows.size());
            int thumbY = thumbY(py, rows.size());
            boolean lit = grab >= 0 || in(mouseX, mouseY, px + BAR_X - 1, thumbY, 6, thumb);
            gui.fill(px + BAR_X, thumbY, px + BAR_X + 4, thumbY + thumb, lit ? 0xFF31D8FF : 0xFF0A6E87);
        }
        gui.fill(px, py + DIVIDER_Y, px + W, py + DIVIDER_Y + 1, 0xFF0A6E87);

        // The read-only inventory grid.
        ItemStack hovered = renderGrid(gui, px, py, mouseX, mouseY);

        // Blocks that drop nothing, then the filter's count and Uncheck all.
        Component warning = warning();
        if (warning != null) {
            int wx = px + SIDE_X;
            int wy = py + WARN_Y;
            for (int row = 0; row < 9; row++) {
                int half = row / 2;
                gui.fill(wx + 5 - half, wy + 1 + row, wx + 6 + half, wy + 2 + row, AMBER);
            }
            gui.fill(wx + 5, wy + 3, wx + 6, wy + 7, 0xFF10141B);
            gui.fill(wx + 5, wy + 8, wx + 6, wy + 9, 0xFF10141B);
            gui.drawWordWrap(font, warning, wx + 14, wy + 1, W - SIDE_X - 20, AMBER);
        }
        gui.drawString(font, Component.translatable("gui.krios_industry.rig_filter.count", filter.size()),
                px + SIDE_X, py + COUNT_Y, 0xFFE8EAF0, false);
        gui.drawString(font, Component.translatable("gui.krios_industry.rig_filter.empty_mines_all"), px + SIDE_X,
                py + EMPTY_Y, 0xFFA9AFBD, false);
        boolean clearHover = !filter.isEmpty() && in(mouseX, mouseY, px + CLEAR_X, py + CLEAR_Y, CLEAR_W, CLEAR_H);
        gui.fill(px + CLEAR_X, py + CLEAR_Y, px + CLEAR_X + CLEAR_W, py + CLEAR_Y + CLEAR_H, 0xFF0C0E13);
        gui.fill(px + CLEAR_X + 1, py + CLEAR_Y + 1, px + CLEAR_X + CLEAR_W - 1, py + CLEAR_Y + CLEAR_H - 1,
                clearHover ? 0xFF34404F : 0xFF262B35);
        gui.drawCenteredString(font, Component.translatable("gui.krios_industry.rig_filter.clear"),
                px + CLEAR_X + CLEAR_W / 2, py + CLEAR_Y + 2, filter.isEmpty() ? 0xFF5A6170 : 0xFFE8EAF0);

        if (hovered != null && !hovered.isEmpty()) {
            gui.renderComponentTooltip(font, List.of(hovered.getHoverName(),
                    Component.translatable(hovered.getItem() instanceof BlockItem
                            ? "gui.krios_industry.rig_filter.grid_add" : "gui.krios_industry.rig_filter.not_a_block")
                            .withStyle(ChatFormatting.GRAY)),
                    mouseX, mouseY);
        } else if (tooltip != null) {
            gui.renderTooltip(font, tooltip, mouseX, mouseY);
        }
        gui.pose().popPose();
    }

    private static void tab(GuiGraphics gui, Font font, int x, int y, int w, boolean active, Component label) {
        gui.fill(x, y, x + w, y + (active ? 15 : 13), active ? 0xFF0A2A34 : 0xFF262B35);
        if (active) {
            gui.fill(x, y + 13, x + w, y + 15, 0xFF31D8FF);
        }
        gui.drawCenteredString(font, label, x + w / 2, y + 3, active ? 0xFF31D8FF : 0xFFA9AFBD);
    }

    /** The grid of the player's inventory, drawn at three quarters; returns the stack under the cursor. */
    private ItemStack renderGrid(GuiGraphics gui, int px, int py, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack hovered = null;
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 9; column++) {
                int x = cellX(px, column);
                int y = cellY(py, row);
                ItemStack stack = mc.player != null ? mc.player.getInventory().getItem(inventoryIndex(row, column))
                        : ItemStack.EMPTY;
                boolean hover = in(mouseX, mouseY, x, y, CELL, CELL);
                boolean block = stack.getItem() instanceof BlockItem;
                gui.fill(x, y, x + CELL, y + CELL, 0xFF0C0E13);
                gui.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1,
                        hover && block ? 0xFF34404F : 0xFF1B202A);
                if (!stack.isEmpty()) {
                    gui.pose().pushPose();
                    gui.pose().translate(x, y, 0);
                    gui.pose().scale(0.75F, 0.75F, 1F);
                    gui.renderFakeItem(stack, 0, 0);
                    gui.pose().popPose();
                    if (!block) {
                        // Not a block: dimmed, it cannot join the list.
                        gui.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0xA010141B);
                    }
                }
                if (hover) {
                    hovered = stack;
                }
            }
        }
        return hovered;
    }

    /** Draws a row; returns its tooltip when the cursor is on its cross. */
    private Component renderRow(GuiGraphics gui, Font font, int px, int y, Row row, RigFilter filter, int mouseX,
            int mouseY) {
        int vx = px + VIEW_X;
        boolean rowHover = in(mouseX, mouseY, vx, y - 1, VIEW_W, ROW_H);
        if (rowHover) {
            gui.fill(vx + 1, y - 1, vx + VIEW_W - 1, y + ROW_H - 2, 0xFF171B22);
        }
        if (row.sample() != null) {
            // A brought-in block's head line: amber, its fold, its cross.
            gui.drawString(font, expanded.contains(row.key()) ? "v" : ">", vx + 4, y, AMBER, false);
            gui.pose().pushPose();
            gui.pose().translate(vx + 14, y, 0);
            gui.pose().scale(0.5F, 0.5F, 1F);
            gui.renderFakeItem(new ItemStack(row.sample()), 0, 0);
            gui.pose().popPose();
            gui.drawString(font, row.label(), vx + 25, y, AMBER, false);
            int cx = vx + VIEW_W - CROSS_W - 2;
            boolean crossHover = in(mouseX, mouseY, cx, y - 1, CROSS_W, ROW_H - 1);
            gui.drawString(font, "x", cx + 2, y, crossHover ? 0xFFE5484D : 0xFFA9AFBD, false);
            return crossHover ? Component.translatable("gui.krios_industry.rig_filter.remove_sample") : null;
        }
        int x = boxX(px, row);
        Check check = checkOf(row.node(), filter);
        gui.fill(x, y, x + BOX, y + BOX, check == Check.CHECKED ? 0xFF9FF0FF : 0xFFA9AFBD);
        gui.fill(x + 1, y + 1, x + BOX - 1, y + BOX - 1, check == Check.CHECKED ? 0xFF31D8FF : 0xFF12151B);
        if (check == Check.PARTIAL) {
            gui.fill(x + 2, y + 3, x + 6, y + 5, 0xFF31D8FF);
        }
        int textX = x + 12;
        if (row.node().isTag()) {
            if (view == View.SURVEY && !row.node().children().isEmpty()) {
                gui.drawString(font, expanded.contains(row.key()) ? "v" : ">", textX, y, 0xFFA9AFBD, false);
            }
            textX += 10;
        } else {
            gui.pose().pushPose();
            gui.pose().translate(textX, y, 0);
            gui.pose().scale(0.5F, 0.5F, 1F);
            gui.renderFakeItem(new ItemStack(row.node().block()), 0, 0);
            gui.pose().popPose();
            textX += 11;
        }
        gui.drawString(font, row.label(), textX, y, check == Check.CHECKED ? 0xFFE8EAF0 : 0xFFA9AFBD, false);
        if (view == View.CHECKED && survey != null && survey.done()) {
            boolean found = row.node().isTag()
                    ? survey.counts().keySet().stream().anyMatch(b -> b.defaultBlockState().is(row.node().tag()))
                    : survey.counts().containsKey(row.node().block());
            Component where = Component.translatable(found ? "gui.krios_industry.rig_filter.in_zone"
                    : "gui.krios_industry.rig_filter.not_surveyed");
            gui.drawString(font, where, vx + VIEW_W - 4 - font.width(where), y, found ? 0xFFA9AFBD : AMBER, false);
        }
        return null;
    }

    /** The blocks found that drop nothing, counted, or null when there are none. */
    private Component warning() {
        if (survey == null || !survey.done()) {
            return null;
        }
        List<Component> parts = new ArrayList<>();
        survey.counts().entrySet().stream()
                .filter(e -> e.getKey().defaultBlockState().is(NO_DROP))
                .sorted(Map.Entry.comparingByKey(RigFilterSurvey.BLOCK_ORDER))
                .forEach(e -> parts.add(Component.literal(e.getValue() + " ").append(e.getKey().getName())));
        if (parts.isEmpty()) {
            return null;
        }
        net.minecraft.network.chat.MutableComponent list = Component.empty();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                list.append(", ");
            }
            list.append(parts.get(i));
        }
        return Component.translatable("gui.krios_industry.rig_filter.no_drop", list);
    }

    // --- Input ---

    boolean click(int screenW, int screenH, double mouseX, double mouseY, int mouseButton) {
        if (!open) {
            return false;
        }
        if (mouseButton != 0) {
            return true;
        }
        int px = panelX(screenW);
        int py = panelY(screenH);
        if (in(mouseX, mouseY, px + W - 16, py + 3, 12, 12)) {
            close();
        } else if (in(mouseX, mouseY, px + TAB_SURVEY_X, py + 3, TAB_SURVEY_W, 15)) {
            view = View.SURVEY;
            scroll = 0;
        } else if (in(mouseX, mouseY, px + TAB_CHECKED_X, py + 3, TAB_CHECKED_W, 15)) {
            view = View.CHECKED;
            scroll = 0;
        } else if (in(mouseX, mouseY, px + SURVEY_X, py + BAR_Y, SURVEY_W, 12)) {
            startSurvey();
        } else if (in(mouseX, mouseY, px + BAR_X - 2, py + VIEW_Y, 8, VIEW_H)) {
            catchBar(py, mouseY);
        } else if (in(mouseX, mouseY, px + CLEAR_X, py + CLEAR_Y, CLEAR_W, CLEAR_H)) {
            if (!filter().isEmpty()) {
                button.accept(QuantumMiningRigBlockEntity.BUTTON_FILTER_CLEAR);
            }
        } else if (in(mouseX, mouseY, px + VIEW_X, py + VIEW_Y, VIEW_W, VIEW_H)) {
            ItemStack carried = menu.getCarried();
            if (!carried.isEmpty()) {
                // A block in hand put down on the list joins it; the stack stays in hand.
                bringIn(carried);
                return true;
            }
            clickRow(px, py, mouseX, mouseY);
        } else {
            clickGrid(px, py, mouseX, mouseY);
        }
        return true;
    }

    private void clickRow(int px, int py, double mouseX, double mouseY) {
        List<Row> rows = rows();
        for (int i = 0; i < rows.size(); i++) {
            int y = rowY(py, i);
            Row row = rows.get(i);
            if (mouseY < y - 1 || mouseY >= y + ROW_H - 1) {
                continue;
            }
            if (row.sample() != null) {
                int cx = px + VIEW_X + VIEW_W - CROSS_W - 2;
                if (mouseX >= cx && mouseX < cx + CROSS_W) {
                    button.accept(RigFilter.encode(RigFilter.OP_REMOVE_SAMPLE,
                            BuiltInRegistries.BLOCK.getId(row.sample())));
                    expanded.remove(row.key());
                } else if (!expanded.remove(row.key())) {
                    expanded.add(row.key());
                }
                return;
            }
            int x = boxX(px, row);
            boolean onBox = mouseX >= x - 2 && mouseX < x + BOX + 2;
            boolean folds = view == View.SURVEY && row.node().isTag() && !row.node().children().isEmpty();
            if (onBox || !folds) {
                toggle(row.node());
            } else if (!expanded.remove(row.key())) {
                expanded.add(row.key());
            }
            return;
        }
    }

    private void clickGrid(int px, int py, double mouseX, double mouseY) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 9; column++) {
                if (in(mouseX, mouseY, cellX(px, column), cellY(py, row), CELL, CELL)) {
                    bringIn(mc.player.getInventory().getItem(inventoryIndex(row, column)));
                    return;
                }
            }
        }
    }

    /**
     * A press on the scrollbar: on the thumb, it is caught where it was
     * pressed; elsewhere on the track, the thumb jumps there, centred on the
     * cursor, and is caught too, so the same press can drag on.
     */
    private void catchBar(int py, double mouseY) {
        int count = rows().size();
        if (maxScroll(count) == 0) {
            return;
        }
        int thumb = thumbHeight(count);
        int top = thumbY(py, count);
        if (mouseY < top || mouseY >= top + thumb) {
            scrollToThumb(py, count, mouseY - thumb / 2.0);
            top = thumbY(py, count);
        }
        grab = (int) mouseY - top;
    }

    /** The mouse moved with a button down: a caught thumb follows it. */
    boolean drag(int screenH, double mouseY) {
        if (!open) {
            return false;
        }
        if (grab >= 0) {
            scrollToThumb(panelY(screenH), rows().size(), mouseY - grab);
        }
        return true;
    }

    /** A button released: the thumb is let go. */
    boolean release() {
        grab = -1;
        return open;
    }

    boolean scroll(int screenW, int screenH, double mouseX, double mouseY, double delta) {
        if (!open) {
            return false;
        }
        int px = panelX(screenW);
        int py = panelY(screenH);
        if (in(mouseX, mouseY, px + VIEW_X, py + VIEW_Y, VIEW_W, VIEW_H) && delta != 0) {
            scroll = Math.max(0, Math.min(maxScroll(rows().size()), scroll - (int) Math.signum(delta) * ROW_H));
        }
        return true;
    }

    boolean key(int keyCode) {
        if (!open) {
            return false;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
        }
        return true;
    }

    // --- Controls and readout (ADR-033) ---

    /**
     * The window's controls: its tabs and buttons; every row in view by its
     * key ("filter.tag.c:ores/iron" checks the tag, "filter.fold.c:ores"
     * unfolds it, "filter.block.minecraft:stone"); a brought-in block's fold
     * and cross ("filter.sample.minecraft:obsidian", "filter.unsample...");
     * and each inventory cell holding something ("filter.inv.8").
     */
    List<KriosTerminalScreen.Control> controls(int screenW, int screenH) {
        List<KriosTerminalScreen.Control> list = new ArrayList<>();
        if (!open) {
            return list;
        }
        int px = panelX(screenW);
        int py = panelY(screenH);
        list.add(new KriosTerminalScreen.Control("filter.close", px + W - 10, py + 9, null));
        list.add(new KriosTerminalScreen.Control("filter.view.survey", px + TAB_SURVEY_X + TAB_SURVEY_W / 2, py + 9,
                view == View.SURVEY));
        list.add(new KriosTerminalScreen.Control("filter.view.checked", px + TAB_CHECKED_X + TAB_CHECKED_W / 2,
                py + 9, view == View.CHECKED));
        list.add(new KriosTerminalScreen.Control("filter.survey", px + SURVEY_X + SURVEY_W / 2, py + BAR_Y + 6, null));
        list.add(new KriosTerminalScreen.Control("filter.clear", px + CLEAR_X + CLEAR_W / 2, py + CLEAR_Y + 6, null));
        list.add(new KriosTerminalScreen.Control("filter.list", px + VIEW_X + VIEW_W / 2, py + VIEW_Y + VIEW_H / 2,
                null));
        Set<String> named = new HashSet<>();
        RigFilter filter = filter();
        List<Row> rows = rows();
        if (maxScroll(rows.size()) > 0) {
            list.add(new KriosTerminalScreen.Control("filter.scrollbar", px + BAR_X + 2,
                    thumbY(py, rows.size()) + thumbHeight(rows.size()) / 2, null));
        }
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (!rowVisible(py, i)) {
                continue;
            }
            int y = rowY(py, i);
            if (row.sample() != null) {
                String id = BuiltInRegistries.BLOCK.getKey(row.sample()).toString();
                list.add(new KriosTerminalScreen.Control("filter.sample." + id, px + VIEW_X + 40, y + BOX / 2,
                        expanded.contains(row.key())));
                list.add(new KriosTerminalScreen.Control("filter.unsample." + id,
                        px + VIEW_X + VIEW_W - CROSS_W / 2 - 2, y + BOX / 2, null));
                continue;
            }
            int x = boxX(px, row);
            String name = "filter." + row.key();
            if (named.add(name)) {
                list.add(new KriosTerminalScreen.Control(name, x + BOX / 2, y + BOX / 2,
                        checkOf(row.node(), filter) == Check.CHECKED));
            }
            if (view == View.SURVEY && row.node().isTag() && !row.node().children().isEmpty()) {
                String fold = "filter.fold." + row.node().tag().location();
                if (named.add(fold)) {
                    list.add(new KriosTerminalScreen.Control(fold, x + BOX + 30, y + BOX / 2,
                            expanded.contains(row.key())));
                }
            }
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            for (int row = 0; row < 4; row++) {
                for (int column = 0; column < 9; column++) {
                    int index = inventoryIndex(row, column);
                    if (!mc.player.getInventory().getItem(index).isEmpty()) {
                        list.add(new KriosTerminalScreen.Control("filter.inv." + index,
                                cellX(px, column) + CELL / 2, cellY(py, row) + CELL / 2, null));
                    }
                }
            }
        }
        return list;
    }

    /** Scrolls the list until the named row is in view, as the wheel would. */
    void reveal(String control, int screenH) {
        if (!open || !control.startsWith("filter.")) {
            return;
        }
        String key = control.startsWith("filter.fold.") ? "tag." + control.substring("filter.fold.".length())
                : control.startsWith("filter.unsample.") ? "sample." + control.substring("filter.unsample.".length())
                        : control.substring("filter.".length());
        List<Row> rows = rows();
        int py = panelY(screenH);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).key().equals(key)) {
                while (!rowVisible(py, i)) {
                    int before = scroll;
                    int y = rowY(py, i);
                    scroll = Math.max(0, Math.min(maxScroll(rows.size()), scroll + (y < py + VIEW_Y ? -ROW_H : ROW_H)));
                    if (scroll == before) {
                        break;
                    }
                }
                return;
            }
        }
    }

    Map<String, Object> readout() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("open", open);
        if (!open) {
            return out;
        }
        RigFilter filter = filter();
        out.put("view", view == View.SURVEY ? "survey" : "checked");
        out.put("surveying", survey != null && !survey.done());
        out.put("chunksLoaded", survey != null ? survey.chunksLoaded() : 0);
        out.put("found", survey != null && survey.done() ? survey.counts().size() : 0);
        out.put("noDrop", survey != null && survey.done()
                ? survey.counts().keySet().stream().filter(b -> b.defaultBlockState().is(NO_DROP)).count() : 0);
        List<String> checked = new ArrayList<>();
        filter.tags().stream().sorted(RigFilterSurvey.TAG_ORDER).forEach(t -> checked.add(RigFilterSurvey.tagKey(t)));
        filter.blocks().stream().sorted(RigFilterSurvey.BLOCK_ORDER)
                .forEach(b -> checked.add(RigFilterSurvey.blockKey(b)));
        out.put("checked", String.join(",", checked));
        List<String> samples = new ArrayList<>();
        for (Block block : samples()) {
            samples.add(BuiltInRegistries.BLOCK.getKey(block).toString());
        }
        out.put("samples", String.join(",", samples));
        out.put("sampleCount", samples.size());
        out.put("rows", rows().size());
        out.put("scroll", scroll);
        out.put("maxScroll", maxScroll(rows().size()));
        return out;
    }
}
