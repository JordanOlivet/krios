package io.lakio.krios.storage.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.lakio.krios.core.client.screen.KriosTerminalScreen;
import io.lakio.krios.storage.console.ConsoleAction;
import io.lakio.krios.storage.console.ConsoleClick;
import io.lakio.krios.storage.console.ConsoleContents;
import io.lakio.krios.storage.console.ConsoleContents.Entry;
import io.lakio.krios.storage.logic.ConsoleQuery;
import io.lakio.krios.storage.logic.ConsoleQuery.Sort;
import io.lakio.krios.storage.menu.ConsoleMenu;
import io.lakio.krios.storage.platform.StorageServices;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

/**
 * The Storage Console's screen (mockup of 2026-12-06): a taller frame
 * (256 x 236) with a search field and a sort button, the storage as a grid
 * of five rows of nine with its scroll bar, its kinds, items and fill on
 * the left rail, the network's energy on the right rail (a deposit costs
 * energy), KOIOS's voice line and the player's inventory.
 */
public class ConsoleScreen extends KriosTerminalScreen<ConsoleMenu> {

    private static final int COLUMNS = 9;
    private static final int ROWS = 5;
    private static final int GRID_X = 46;
    private static final int GRID_Y = 38;
    private static final int CELL = 18;
    private static final int BAR_X = 210;
    private static final int BAR_WIDTH = 4;
    private static final int BAR_HEIGHT = ROWS * CELL;
    private static final int SEARCH_X = 46;
    private static final int SEARCH_Y = 23;
    private static final int SEARCH_WIDTH = 122;
    private static final int SORT_X = 172;
    private static final int SORT_WIDTH = 36;
    private static final int CONTROL_HEIGHT = 12;
    private static final int GAUGE_X = 227;
    private static final int GAUGE_Y = 38;
    private static final int GAUGE_HEIGHT = 59;
    private static final int VOICE_Y = 131;
    private static final int RAIL_X = 8;
    private static final int COLOR_LABEL = 0xFFA9AFBD;

    /** The player's order and search for the session: they outlive the screen, not the game. */
    private static Sort sort = Sort.COUNT;
    private static String search = "";

    private EditBox searchBox;
    private int scrollRow;
    private boolean scrollGrabbed;
    /** The view as last built, and what it was built from. */
    private List<Entry> view = List.of();
    private ConsoleContents viewOf;
    private String viewSearch;
    private Sort viewSort;

    public ConsoleScreen(ConsoleMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 256;
        imageHeight = 236;
        inventoryLabelX = 47;
        inventoryLabelY = 142;
    }

    @Override
    protected void init() {
        super.init();
        searchBox = new EditBox(font, leftPos + SEARCH_X + 3, topPos + SEARCH_Y + 2, SEARCH_WIDTH - 6, 9,
                Component.translatable("gui.krios_storage.console.search"));
        searchBox.setBordered(false);
        searchBox.setMaxLength(50);
        searchBox.setTextColor(0xFFE8EAF0);
        searchBox.setHint(Component.translatable("gui.krios_storage.console.search").withColor(COLOR_LABEL & 0xFFFFFF));
        searchBox.setValue(search);
        searchBox.setResponder(text -> {
            search = text;
            scrollRow = 0;
        });
        addRenderableWidget(searchBox);
    }

    @Override
    protected int terminalStatus() {
        return menu.networkStatus();
    }

    /** What the grid shows: the storage filtered by the search, in the player's order. */
    private List<Entry> view() {
        ConsoleContents contents = menu.contents();
        if (contents != viewOf || !search.equals(viewSearch) || sort != viewSort) {
            view = ConsoleQuery.view(contents.entries(), search, sort, entry -> entry.item().getHoverName().getString(),
                    entry -> BuiltInRegistries.ITEM.getKey(entry.item().getItem()).toString(), Entry::count);
            viewOf = contents;
            viewSearch = search;
            viewSort = sort;
            scrollRow = Mth.clamp(scrollRow, 0, maxScroll());
        }
        return view;
    }

    private int maxScroll() {
        return Math.max(0, (view.size() + COLUMNS - 1) / COLUMNS - ROWS);
    }

    /** The entry in the grid's cell under the point (screen space), or -1. */
    private int cellAt(double mouseX, double mouseY) {
        int x = (int) Math.floor(mouseX) - leftPos - GRID_X;
        int y = (int) Math.floor(mouseY) - topPos - GRID_Y;
        if (x < 0 || y < 0 || x >= COLUMNS * CELL || y >= ROWS * CELL) {
            return -1;
        }
        return (scrollRow + y / CELL) * COLUMNS + x / CELL;
    }

    // --- Drawing ---

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        renderCodexFrame(gui);
        for (Slot slot : menu.slots) {
            drawCell(gui, leftPos + slot.x - 1, topPos + slot.y - 1);
        }
        List<Entry> entries = view();
        int hovered = cellAt(mouseX, mouseY);
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int x = leftPos + GRID_X + col * CELL;
                int y = topPos + GRID_Y + row * CELL;
                drawCell(gui, x, y);
                int index = (scrollRow + row) * COLUMNS + col;
                if (index < entries.size()) {
                    drawEntry(gui, entries.get(index), x + 1, y + 1);
                }
                if (index == hovered) {
                    // Over the item (at z 150), as vanilla's slot highlight is.
                    gui.pose().pushPose();
                    gui.pose().translate(0, 0, 200);
                    gui.fill(x + 1, y + 1, x + 17, y + 17, 0x80FFFFFF);
                    gui.pose().popPose();
                }
            }
        }
        // The search field's border, and the sort button.
        int sx = leftPos + SEARCH_X;
        int sy = topPos + SEARCH_Y;
        gui.fill(sx, sy, sx + SEARCH_WIDTH, sy + CONTROL_HEIGHT, 0xFF000000 | COLOR_ACCENT_DIM);
        gui.fill(sx + 1, sy + 1, sx + SEARCH_WIDTH - 1, sy + CONTROL_HEIGHT - 1, 0xFF0C0E13);
        drawScrollBar(gui);
        drawGauge(gui);
    }

    private static void drawCell(GuiGraphics gui, int x, int y) {
        gui.fill(x, y, x + 18, y + 18, 0xFF0C0E13);
        gui.fill(x + 1, y + 1, x + 17, y + 17, 0xFF1B202A);
    }

    /** The item and its count at half size, so 18.4k fits under it. */
    private void drawEntry(GuiGraphics gui, Entry entry, int x, int y) {
        gui.renderItem(entry.item(), x, y);
        String count = ConsoleQuery.compact(entry.count());
        gui.pose().pushPose();
        gui.pose().translate(x + 16, y + 16, 300);
        gui.pose().scale(0.5F, 0.5F, 1);
        gui.drawString(font, count, -font.width(count), -8, 0xFFFFFFFF, true);
        gui.pose().popPose();
    }

    private void drawScrollBar(GuiGraphics gui) {
        int x = leftPos + BAR_X;
        int y = topPos + GRID_Y;
        gui.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF0C0E13);
        int max = maxScroll();
        int thumb = thumbHeight();
        int top = max == 0 ? 0 : (BAR_HEIGHT - thumb) * scrollRow / max;
        gui.fill(x, y + top, x + BAR_WIDTH, y + top + thumb, 0xFF000000 | (max == 0 ? COLOR_TEXT_DIM : COLOR_ACCENT_DIM));
    }

    private int thumbHeight() {
        int rows = (view.size() + COLUMNS - 1) / COLUMNS;
        return rows <= ROWS ? BAR_HEIGHT : Math.max(8, BAR_HEIGHT * ROWS / rows);
    }

    private void drawGauge(GuiGraphics gui) {
        int x = leftPos + GAUGE_X;
        int y = topPos + GAUGE_Y;
        gui.fill(x, y, x + 10, y + GAUGE_HEIGHT, 0xFF0C0E13);
        gui.fill(x + 1, y + 1, x + 9, y + GAUGE_HEIGHT - 1, 0xFF12151B);
        int fill = (GAUGE_HEIGHT - 2) * energyPercent() / 100;
        if (fill > 0) {
            int bottom = y + GAUGE_HEIGHT - 1;
            gui.fill(x + 1, bottom - fill, x + 9, bottom, 0xFFFFB03A);
            gui.fill(x + 1, bottom - fill, x + 9, bottom - fill + 1, 0xFFFFD98A);
        }
    }

    private int energyPercent() {
        int capacity = menu.energyCapacity();
        return capacity <= 0 ? 0 : (int) Math.min(100, (long) menu.energy() * 100 / capacity);
    }

    private int fillPercent() {
        ConsoleContents contents = menu.contents();
        return contents.slots() <= 0 ? 0 : (int) Math.min(100, (long) contents.slotsUsed() * 100 / contents.slots());
    }

    private long items() {
        long total = 0;
        for (Entry entry : menu.contents().entries()) {
            total += entry.count();
        }
        return total;
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        renderTerminalHeader(gui, mouseX, mouseY);
        renderCloseCross(gui, mouseX, mouseY);
        ConsoleContents contents = menu.contents();
        gui.drawString(font, Component.translatable("gui.krios_storage.kinds"), RAIL_X, 38, COLOR_LABEL, false);
        gui.drawString(font, Integer.toString(contents.entries().size()), RAIL_X, 48, 0xFF000000 | COLOR_TEXT, false);
        gui.drawString(font, Component.translatable("gui.krios_storage.console.items"), RAIL_X, 64, COLOR_LABEL, false);
        gui.drawString(font, ConsoleQuery.compact(items()), RAIL_X, 74, 0xFF000000 | COLOR_TEXT, false);
        gui.drawString(font, Component.translatable("gui.krios_storage.console.full"), RAIL_X, 90, COLOR_LABEL, false);
        gui.drawString(font, fillPercent() + " %", RAIL_X, 100, 0xFF000000 | COLOR_TEXT, false);
        String energy = energyPercent() + " %";
        gui.drawString(font, energy, GAUGE_X + 5 - font.width(energy) / 2, 100, 0xFF000000 | COLOR_ENERGY, false);

        boolean sortHover = isSortHit(mouseX, mouseY);
        gui.fill(SORT_X, SEARCH_Y, SORT_X + SORT_WIDTH, SEARCH_Y + CONTROL_HEIGHT, 0xFF0C0E13);
        gui.fill(SORT_X + 1, SEARCH_Y + 1, SORT_X + SORT_WIDTH - 1, SEARCH_Y + CONTROL_HEIGHT - 1,
                sortHover ? 0xFF323845 : 0xFF262B35);
        Component sortLabel = Component.translatable(sort == Sort.COUNT ? "gui.krios_storage.console.sort.count"
                : "gui.krios_storage.console.sort.name");
        gui.drawString(font, sortLabel, SORT_X + (SORT_WIDTH - font.width(sortLabel)) / 2, SEARCH_Y + 2,
                sortHover ? 0xFFE8EAF0 : COLOR_LABEL, false);

        String cursor = (Util.getMillis() / 500) % 2 == 0 ? "_" : "";
        gui.drawString(font, Component.literal("> ").append(contents.status().line()).append(cursor), 47, VOICE_Y,
                contents.status().fine() ? 0xFF5FC8DC : 0xFFFFB03A, false);
        gui.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, COLOR_TEXT_DIM, false);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        super.render(gui, mouseX, mouseY, partialTick);
        int index = cellAt(mouseX, mouseY);
        if (index >= 0 && index < view().size() && menu.getCarried().isEmpty()) {
            Entry entry = view().get(index);
            List<Component> lines = new ArrayList<>(getTooltipFromContainerItem(entry.item()));
            lines.add(Component.translatable("gui.krios_storage.console.held", entry.count()).withColor(COLOR_LABEL & 0xFFFFFF));
            gui.renderTooltip(font, lines, entry.item().getTooltipImage(), mouseX, mouseY);
        } else {
            renderTooltip(gui, mouseX, mouseY);
        }
        renderTerminalOverlays(gui, mouseX, mouseY);
    }

    // --- Input ---

    private boolean isSortHit(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        return x >= SORT_X && x < SORT_X + SORT_WIDTH && y >= SEARCH_Y && y < SEARCH_Y + CONTROL_HEIGHT;
    }

    private boolean isBarHit(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        return x >= BAR_X && x < BAR_X + BAR_WIDTH && y >= GRID_Y && y < GRID_Y + BAR_HEIGHT;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isBooting()) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        // The search keeps the focus only while clicked: elsewhere, the keys go back to the game.
        searchBox.setFocused(searchBox.isMouseOver(mouseX, mouseY));
        if (isCloseCrossHit(mouseX, mouseY)) {
            onClose();
            return true;
        }
        if (isSortHit(mouseX, mouseY)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            sort = sort.next();
            return true;
        }
        if (isBarHit(mouseX, mouseY)) {
            // A press on the track jumps the thumb there, centred on the cursor; the press holds it.
            scrollGrabbed = true;
            scrollTo(mouseY);
            return true;
        }
        int index = cellAt(mouseX, mouseY);
        if (index >= 0 && (button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT)) {
            clickCell(index, button);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** A click in the grid: the server decides, and the grid follows the contents it sends back. */
    private void clickCell(int index, int button) {
        boolean right = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT;
        ConsoleContents contents = menu.contents();
        if (!menu.getCarried().isEmpty()) {
            send(contents, -1, right ? ConsoleAction.PUT_ONE : ConsoleAction.PUT_ALL);
            return;
        }
        List<Entry> entries = view();
        if (index >= entries.size()) {
            return;
        }
        ConsoleAction action = hasShiftDown() ? ConsoleAction.TAKE_TO_INVENTORY
                : right ? ConsoleAction.TAKE_HALF : ConsoleAction.TAKE_STACK;
        // The entry's place in the list the server sent: the server finds the item there, none crosses the wire.
        send(contents, contents.entries().indexOf(entries.get(index)), action);
    }

    private void send(ConsoleContents contents, int index, ConsoleAction action) {
        StorageServices.NETWORKING.sendToServer(new ConsoleClick(menu.containerId, contents.revision(), index, action));
    }

    private void scrollTo(double mouseY) {
        int max = maxScroll();
        if (max == 0) {
            return;
        }
        int thumb = thumbHeight();
        double top = mouseY - topPos - GRID_Y - thumb / 2.0;
        scrollRow = Mth.clamp((int) Math.round(top * max / (BAR_HEIGHT - thumb)), 0, max);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (scrollGrabbed) {
            scrollTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean grabbed = scrollGrabbed;
        scrollGrabbed = false;
        boolean handled = super.mouseReleased(mouseX, mouseY, button);
        return grabbed || handled;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (cellAt(mouseX, mouseY) >= 0 || isBarHit(mouseX, mouseY)) {
            scrollRow = Mth.clamp(scrollRow - (int) Math.signum(scrollY), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** While the search has the focus, every key but Escape is typed there: the inventory key does not close the screen. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            searchBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        super.removed();
        scrollGrabbed = false;
    }

    // --- For the scenarios ---

    @Override
    public List<Control> controls() {
        List<Control> controls = super.controls();
        controls.add(closeControl());
        controls.add(new Control("sort", leftPos + SORT_X + SORT_WIDTH / 2, topPos + SEARCH_Y + CONTROL_HEIGHT / 2, null));
        controls.add(new Control("search", leftPos + SEARCH_X + SEARCH_WIDTH / 2, topPos + SEARCH_Y + CONTROL_HEIGHT / 2,
                searchBox.isFocused()));
        int max = maxScroll();
        int thumb = thumbHeight();
        int top = max == 0 ? 0 : (BAR_HEIGHT - thumb) * scrollRow / max;
        controls.add(new Control("scrollbar", leftPos + BAR_X + BAR_WIDTH / 2, topPos + GRID_Y + top + thumb / 2, null));
        for (int cell = 0; cell < ROWS * COLUMNS; cell++) {
            controls.add(new Control("grid." + cell, leftPos + GRID_X + (cell % COLUMNS) * CELL + 9,
                    topPos + GRID_Y + (cell / COLUMNS) * CELL + 9, null));
        }
        return controls;
    }

    @Override
    public Map<String, Object> readout() {
        Map<String, Object> out = super.readout();
        ConsoleContents contents = menu.contents();
        List<Entry> entries = view();
        out.put("voice", phraseKey(contents.status().line()));
        out.put("working", contents.status().fine());
        out.put("kinds", contents.entries().size());
        out.put("items", items());
        out.put("fill", fillPercent());
        out.put("energy", energyPercent());
        out.put("search", search);
        out.put("sort", sort.name().toLowerCase(java.util.Locale.ROOT));
        out.put("shown", entries.size());
        out.put("scroll", scrollRow);
        out.put("scrollMax", maxScroll());
        Entry first = entries.isEmpty() ? null : entries.get(Math.min(entries.size() - 1, scrollRow * COLUMNS));
        out.put("first", first == null ? "" : BuiltInRegistries.ITEM.getKey(first.item().getItem()).getPath() + " x" + first.count());
        return out;
    }
}
