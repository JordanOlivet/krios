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
import io.lakio.krios.industry.machine.rig.MiningZone;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigBlockEntity;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigMenu;
import io.lakio.krios.industry.machine.rig.RigFilter;
import io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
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
 * The Quantum Mining Rig's filter window (ADR-040, mockup 2026-12-01): an
 * overlay of the Codex's size with two views. <b>Survey</b> shows the tree
 * of what the zone holds ({@link RigFilterSurvey}): tags, their sub-tags,
 * the blocks found; every line is checked or unchecked on the spot. A slot
 * takes a block: an empty-handed click hides the window over the terminal
 * and the next click on a slot of the inventory picks its block, the item
 * left where it is (user, play test: the window covers the inventory); a
 * block already in hand is taken at once. The block heads the tree with
 * itself and its tags; taken back, only what was checked stays. <b>Checked</b>
 * lists the filter flat, each line unchecked there, with whether the survey
 * found it. Blocks that drop nothing are named in amber. Nothing is typed:
 * each check is a menu button ({@link RigFilter}), and the filter comes back
 * in the Rig's update tag.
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
    private static final int SLOT_X = 296;
    private static final int SLOT_Y = 21;
    private static final int VIEW_X = 6;
    private static final int VIEW_Y = 42;
    private static final int VIEW_W = 302;
    private static final int VIEW_H = 156;
    private static final int ROW_H = 11;
    private static final int WARN_Y = 202;
    private static final int FOOTER_Y = 225;
    private static final int CLEAR_X = 224;
    private static final int CLEAR_Y = 230;
    private static final int CLEAR_W = 90;
    private static final int CLEAR_H = 12;
    private static final int BOX = 8;

    /** Blocks the zone's survey flags in amber: they drop nothing and never come back. */
    static final TagKey<Block> NO_DROP = TagKey.create(Registries.BLOCK, Constants.id("mining_rig_no_drop"));

    private enum View { SURVEY, CHECKED }

    /** A line on screen: a node of the tree, or the dropped block's header. */
    private record Row(String key, RigFilterSurvey.Node node, int depth, Component label, boolean header) {
    }

    private final QuantumMiningRigMenu menu;
    private final IntConsumer button;

    private boolean open;
    private View view = View.SURVEY;
    private RigFilterSurvey survey;
    private List<RigFilterSurvey.Node> tree = List.of();
    private boolean treeBuilt;
    private final Set<String> expanded = new HashSet<>();
    private Block dropped;
    /** The window is hidden while the player picks a block in the inventory. */
    private boolean picking;
    private int scroll;
    private List<TagKey<Block>> tagIndex = List.of();
    private final Map<TagKey<Block>, Integer> tagRanks = new HashMap<>();

    RigFilterWindow(QuantumMiningRigMenu menu, IntConsumer button) {
        this.menu = menu;
        this.button = button;
    }

    boolean isOpen() {
        return open;
    }

    /** Open and on screen: not hidden for a pick. */
    boolean isShown() {
        return open && !picking;
    }

    boolean isPicking() {
        return open && picking;
    }

    /** The pick's end: the block of the slot clicked, or null to cancel; the window comes back. */
    void pick(Block block) {
        picking = false;
        if (block != null) {
            dropped = block;
            view = View.SURVEY;
            scroll = 0;
        }
    }

    void open() {
        if (open) {
            return;
        }
        open = true;
        view = View.SURVEY;
        scroll = 0;
        tagIndex = RigFilter.tagIndex();
        tagRanks.clear();
        for (int i = 0; i < tagIndex.size(); i++) {
            tagRanks.put(tagIndex.get(i), i);
        }
        startSurvey();
    }

    void close() {
        open = false;
        picking = false;
        survey = null;
        dropped = null;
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

    /** The filter as the client last received it (the Rig's update tag). */
    private RigFilter filter() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getBlockEntity(menu.machinePos()) instanceof QuantumMiningRigBlockEntity rig) {
            return rig.filter();
        }
        return new RigFilter();
    }

    // --- Rows ---

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        if (view == View.CHECKED) {
            RigFilter filter = filter();
            List<TagKey<Block>> tags = new ArrayList<>(filter.tags());
            tags.sort(RigFilterSurvey.TAG_ORDER);
            for (TagKey<Block> tag : tags) {
                rows.add(new Row(RigFilterSurvey.tagKey(tag),
                        new RigFilterSurvey.Node(RigFilterSurvey.tagKey(tag), tag, null, 0, List.of()), 0,
                        Component.literal(tag.location().toString()), false));
            }
            List<Block> blocks = new ArrayList<>(filter.blocks());
            blocks.sort(RigFilterSurvey.BLOCK_ORDER);
            for (Block block : blocks) {
                rows.add(new Row(RigFilterSurvey.blockKey(block), RigFilterSurvey.blockNode(block, 0), 0,
                        block.getName(), false));
            }
            return rows;
        }
        if (dropped != null) {
            rows.add(new Row("dropped", null, 0,
                    Component.translatable("gui.krios_industry.rig_filter.dropped", dropped.getName()), true));
            rows.add(new Row(RigFilterSurvey.blockKey(dropped), RigFilterSurvey.blockNode(dropped, 1), 1,
                    Component.translatable("gui.krios_industry.rig_filter.this_block", dropped.getName()), false));
            List<TagKey<Block>> tags = new ArrayList<>(dropped.builtInRegistryHolder().tags().toList());
            tags.sort(RigFilterSurvey.TAG_ORDER);
            for (TagKey<Block> tag : tags) {
                rows.add(new Row(RigFilterSurvey.tagKey(tag),
                        new RigFilterSurvey.Node(RigFilterSurvey.tagKey(tag), tag, null, 1, List.of()), 1,
                        Component.literal(tag.location().toString()), false));
            }
        }
        for (RigFilterSurvey.Node node : tree) {
            flatten(node, rows);
        }
        return rows;
    }

    private void flatten(RigFilterSurvey.Node node, List<Row> rows) {
        Component label = node.isTag() ? Component.literal(node.tag().location().toString()) : node.block().getName();
        rows.add(new Row(node.key(), node, node.depth(), label, false));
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

    private static boolean in(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private int maxScroll(int rowCount) {
        return Math.max(0, rowCount * ROW_H + 4 - VIEW_H);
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

    // --- Render ---

    void render(GuiGraphics gui, Font font, int screenW, int screenH, int feedStatus, int mouseX, int mouseY) {
        if (!isShown()) {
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
        int px = panelX(screenW);
        int py = panelY(screenH);
        gui.pose().pushPose();
        // Above the slots' count text (z 300), as the zone map.
        gui.pose().translate(0, 0, 400);
        gui.fill(0, 0, screenW, screenH, 0xB0000000);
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

        // The survey bar and the drop slot.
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
                : Component.translatable("gui.krios_industry.rig_filter.chunks", survey.chunksLoaded(), survey.chunks());
        gui.drawString(font, status, bx + SURVEY_W + 6, by + 2, 0xFFA9AFBD, false);
        Component dropHint = Component.translatable("gui.krios_industry.rig_filter.drop_hint");
        gui.drawString(font, dropHint, px + SLOT_X - 4 - font.width(dropHint), by + 2, 0xFFA9AFBD, false);
        int sx = px + SLOT_X;
        int sy = py + SLOT_Y;
        gui.fill(sx, sy, sx + 18, sy + 18, 0xFF0C0E13);
        gui.fill(sx + 1, sy + 1, sx + 17, sy + 17, in(mouseX, mouseY, sx, sy, 18, 18) ? 0xFF262B35 : 0xFF1B202A);
        if (dropped != null) {
            gui.renderFakeItem(new ItemStack(dropped), sx + 1, sy + 1);
        }

        // The viewport.
        int vx = px + VIEW_X;
        int vy = py + VIEW_Y;
        gui.fill(vx - 1, vy - 1, vx + VIEW_W + 1, vy + VIEW_H + 1, 0xFF0C0E13);
        gui.fill(vx, vy, vx + VIEW_W, vy + VIEW_H, 0xFF12151B);
        List<Row> rows = rows();
        scroll = Math.min(scroll, maxScroll(rows.size()));
        gui.enableScissor(vx, vy, vx + VIEW_W, vy + VIEW_H);
        for (int i = 0; i < rows.size(); i++) {
            int y = rowY(py, i);
            if (y + ROW_H < vy || y > vy + VIEW_H) {
                continue;
            }
            renderRow(gui, font, px, y, rows.get(i), filter, mouseX, mouseY);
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
        // Scrollbar.
        gui.fill(px + 310, vy, px + 314, vy + VIEW_H, 0xFF1B202A);
        int max = maxScroll(rows.size());
        if (max > 0) {
            int thumb = Math.max(12, VIEW_H * VIEW_H / (rows.size() * ROW_H + 4));
            int thumbY = vy + (VIEW_H - thumb) * scroll / max;
            gui.fill(px + 310, thumbY, px + 314, thumbY + thumb, 0xFF0A6E87);
        }

        // Blocks that drop nothing, in amber.
        Component warning = warning();
        if (warning != null) {
            int amber = 0xFFFFB03A;
            int wx = px + 6;
            int wy = py + WARN_Y;
            for (int row = 0; row < 9; row++) {
                int half = row / 2;
                gui.fill(wx + 5 - half, wy + 1 + row, wx + 6 + half, wy + 2 + row, amber);
            }
            gui.fill(wx + 5, wy + 3, wx + 6, wy + 7, 0xFF10141B);
            gui.fill(wx + 5, wy + 8, wx + 6, wy + 9, 0xFF10141B);
            gui.drawWordWrap(font, warning, px + 20, wy + 1, 292, amber);
        }

        // Footer.
        gui.fill(px, py + FOOTER_Y, px + W, py + FOOTER_Y + 1, 0xFF0A6E87);
        gui.drawString(font, Component.translatable("gui.krios_industry.rig_filter.count", filter.size()), px + 6,
                py + 232, 0xFFE8EAF0, false);
        gui.drawString(font, Component.translatable("gui.krios_industry.rig_filter.empty_mines_all"), px + 116,
                py + 232, 0xFFA9AFBD, false);
        boolean clearHover = !filter.isEmpty() && in(mouseX, mouseY, px + CLEAR_X, py + CLEAR_Y, CLEAR_W, CLEAR_H);
        gui.fill(px + CLEAR_X, py + CLEAR_Y, px + CLEAR_X + CLEAR_W, py + CLEAR_Y + CLEAR_H, 0xFF0C0E13);
        gui.fill(px + CLEAR_X + 1, py + CLEAR_Y + 1, px + CLEAR_X + CLEAR_W - 1, py + CLEAR_Y + CLEAR_H - 1,
                clearHover ? 0xFF34404F : 0xFF262B35);
        gui.drawCenteredString(font, Component.translatable("gui.krios_industry.rig_filter.clear"),
                px + CLEAR_X + CLEAR_W / 2, py + CLEAR_Y + 2, filter.isEmpty() ? 0xFF5A6170 : 0xFFE8EAF0);

        if (in(mouseX, mouseY, sx, sy, 18, 18)) {
            gui.renderComponentTooltip(font, List.of(
                    Component.translatable("gui.krios_industry.rig_filter.drop_hint"),
                    Component.translatable("gui.krios_industry.rig_filter.drop_tooltip")
                            .withStyle(net.minecraft.ChatFormatting.GRAY)), mouseX, mouseY);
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

    private void renderRow(GuiGraphics gui, Font font, int px, int y, Row row, RigFilter filter, int mouseX,
            int mouseY) {
        int vx = px + VIEW_X;
        if (in(mouseX, mouseY, vx, y - 1, VIEW_W, ROW_H)) {
            gui.fill(vx + 1, y - 1, vx + VIEW_W - 1, y + ROW_H - 2, 0xFF171B22);
        }
        if (row.header()) {
            gui.drawString(font, row.label(), vx + 4, y, 0xFFFFB03A, false);
            return;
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
            gui.drawString(font, where, vx + VIEW_W - 4 - font.width(where), y, found ? 0xFFA9AFBD : 0xFFFFB03A, false);
        }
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
        if (!isShown()) {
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
        } else if (in(mouseX, mouseY, px + SLOT_X, py + SLOT_Y, 18, 18)) {
            ItemStack carried = menu.getCarried();
            if (carried.getItem() instanceof BlockItem blockItem) {
                dropped = blockItem.getBlock();
                view = View.SURVEY;
                scroll = 0;
            } else if (carried.isEmpty()) {
                if (dropped != null) {
                    dropped = null;
                } else {
                    picking = true;
                }
            }
        } else if (in(mouseX, mouseY, px + CLEAR_X, py + CLEAR_Y, CLEAR_W, CLEAR_H)) {
            if (!filter().isEmpty()) {
                button.accept(QuantumMiningRigBlockEntity.BUTTON_FILTER_CLEAR);
            }
        } else if (in(mouseX, mouseY, px + VIEW_X, py + VIEW_Y, VIEW_W, VIEW_H)) {
            List<Row> rows = rows();
            for (int i = 0; i < rows.size(); i++) {
                int y = rowY(py, i);
                Row row = rows.get(i);
                if (row.header() || mouseY < y - 1 || mouseY >= y + ROW_H - 1) {
                    continue;
                }
                int x = boxX(px, row);
                boolean onBox = mouseX >= x - 2 && mouseX < x + BOX + 2;
                boolean folds = view == View.SURVEY && row.node().isTag() && !row.node().children().isEmpty();
                if (onBox || !folds) {
                    toggle(row.node());
                } else if (!expanded.remove(row.key())) {
                    expanded.add(row.key());
                }
                break;
            }
        }
        return true;
    }

    boolean scroll(int screenW, int screenH, double mouseX, double mouseY, double delta) {
        if (!isShown()) {
            return false;
        }
        int px = panelX(screenW);
        int py = panelY(screenH);
        if (in(mouseX, mouseY, px + VIEW_X, py + VIEW_Y, VIEW_W, VIEW_H) && delta != 0) {
            scroll = Math.max(0, Math.min(maxScroll(rows().size()), scroll - (int) Math.signum(delta) * ROW_H));
        }
        return true;
    }

    /** Escape cancels a pick, else closes the window; the window takes every key while open. */
    boolean key(int keyCode) {
        if (!open) {
            return false;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (picking) {
                pick(null);
            } else {
                close();
            }
        }
        return true;
    }

    // --- Controls and readout (ADR-033) ---

    /**
     * The window's controls: its tabs, buttons and slot, and every row in
     * view by its key ("filter.tag.c:ores/iron" checks the tag,
     * "filter.fold.c:ores" unfolds it, "filter.block.minecraft:stone").
     */
    List<KriosTerminalScreen.Control> controls(int screenW, int screenH) {
        List<KriosTerminalScreen.Control> list = new ArrayList<>();
        if (!isShown()) {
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
        list.add(new KriosTerminalScreen.Control("filter.slot", px + SLOT_X + 9, py + SLOT_Y + 9, dropped != null));
        list.add(new KriosTerminalScreen.Control("filter.clear", px + CLEAR_X + CLEAR_W / 2, py + CLEAR_Y + 6, null));
        Set<String> named = new HashSet<>();
        RigFilter filter = filter();
        List<Row> rows = rows();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row.header() || !rowVisible(py, i)) {
                continue;
            }
            int y = rowY(py, i);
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
        return list;
    }

    /** Scrolls the list until the named row is in view, as the wheel would. */
    void reveal(String control, int screenH) {
        if (!isShown() || !control.startsWith("filter.")) {
            return;
        }
        String key = control.startsWith("filter.fold.") ? "tag." + control.substring("filter.fold.".length())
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
        out.put("picking", picking);
        out.put("surveying", survey != null && !survey.done());
        out.put("chunksLoaded", survey != null ? survey.chunksLoaded() : 0);
        out.put("found", survey != null && survey.done() ? survey.counts().size() : 0);
        out.put("noDrop", survey != null && survey.done()
                ? survey.counts().keySet().stream().filter(b -> b.defaultBlockState().is(NO_DROP)).count() : 0);
        List<String> checked = new ArrayList<>();
        filter.tags().stream().sorted(RigFilterSurvey.TAG_ORDER).forEach(t -> checked.add(RigFilterSurvey.tagKey(t)));
        filter.blocks().stream().sorted(RigFilterSurvey.BLOCK_ORDER).forEach(b -> checked.add(RigFilterSurvey.blockKey(b)));
        out.put("checked", String.join(",", checked));
        out.put("dropped", dropped == null ? "" : BuiltInRegistries.BLOCK.getKey(dropped).toString());
        out.put("rows", rows().size());
        return out;
    }
}
