package io.lakio.krios.storage.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import io.lakio.krios.core.client.screen.KriosTerminalScreen;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.menu.PieceMenu;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The frame the screens of the pieces share (the mockups of 2026-12-06):
 * the machine terminals' 256 x 194 frame with the player's inventory, a
 * rail on the left, the nine filter lines in one row aligned with the
 * inventory, and KOIOS's voice line under them, cyan while the piece
 * works and amber while it waits.
 */
public abstract class PieceScreen<T extends PieceMenu> extends KriosTerminalScreen<T> {

    protected static final int RAIL_X = 8;
    protected static final int WORK_X = 47;
    /** The right end of the work area: the last filter line's. */
    protected static final int WORK_RIGHT = 208;
    private static final int FILTER_TITLE_Y = 52;
    private static final int VOICE_Y = 86;
    private static final int VOICE_WIDTH = 162;
    private static final int COLOR_VOICE_WAITING = 0xFFFFB03A;
    private static final int COLOR_VOICE_WORKING = 0xFF5FC8DC;
    protected static final int COLOR_LABEL = 0xFFA9AFBD;

    /** A button of the frame: its place (frame space) and the menu button it presses. */
    protected record Button(String name, int x, int y, int width, int height, int id) {

        boolean contains(double frameX, double frameY) {
            return frameX >= x && frameX < x + width && frameY >= y && frameY < y + height;
        }
    }

    protected PieceScreen(T menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 256;
        imageHeight = 194;
        inventoryLabelX = WORK_X;
        inventoryLabelY = 104;
    }

    @Override
    protected int terminalStatus() {
        return menu.networkStatus();
    }

    /** The buttons of this piece's screen. */
    protected abstract List<Button> buttons();

    /** What the piece draws in the frame, in frame space: its rail, its buttons, its lines of text. */
    protected abstract void renderPiece(GuiGraphics gui, int mouseX, int mouseY);

    /** What KOIOS says of the piece. */
    protected abstract Component voice();

    /** True while the piece works: the voice is cyan, amber otherwise. */
    protected abstract boolean voiceWorking();

    /** The name of the block the piece serves. */
    protected Component servedName() {
        return minecraft.level.getBlockState(menu.servedPos()).getBlock().getName();
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        renderCodexFrame(gui);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x - 1;
            int y = topPos + slot.y - 1;
            boolean identical = slot.index < StorageBalance.FILTER_LINES && menu.identical(slot.index);
            gui.fill(x, y, x + 18, y + 18, identical ? 0xFF000000 | COLOR_ACCENT : 0xFF0C0E13);
            gui.fill(x + 1, y + 1, x + 17, y + 17, 0xFF1B202A);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        renderTerminalHeader(gui, mouseX, mouseY);
        renderCloseCross(gui, mouseX, mouseY);
        renderPiece(gui, mouseX, mouseY);
        String cursor = (Util.getMillis() / 500) % 2 == 0 ? "_" : "";
        gui.drawWordWrap(font, Component.literal("> ").append(voice()).append(cursor), WORK_X, VOICE_Y, VOICE_WIDTH,
                voiceWorking() ? COLOR_VOICE_WORKING : COLOR_VOICE_WAITING);
        gui.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, COLOR_TEXT_DIM, false);
    }

    /** The title of the filter row: whether a filter is required, and the legend of the identical mark. */
    protected void drawFilterTitle(GuiGraphics gui, boolean required) {
        Component title = Component.translatable("gui.krios_storage.filter").withColor(COLOR_ACCENT)
                .append(Component.translatable(required ? "gui.krios_storage.filter.required"
                        : "gui.krios_storage.filter.optional").withColor(COLOR_LABEL & 0xFFFFFF));
        gui.drawString(font, title, WORK_X, FILTER_TITLE_Y, 0xFFFFFFFF, false);
        Component legend = legend();
        gui.drawString(font, legend, WORK_RIGHT - font.width(legend), FILTER_TITLE_Y, 0xFF000000 | COLOR_ACCENT, false);
    }

    private static Component legend() {
        return Component.translatable("gui.krios_storage.filter.identical");
    }

    // --- The hint of a filter line: what it takes, and the clicks that change it ---

    private boolean onLegend(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        return x >= WORK_RIGHT - font.width(legend()) && x < WORK_RIGHT && y >= FILTER_TITLE_Y && y < FILTER_TITLE_Y + 9;
    }

    private static Component hint(String key, int color) {
        return Component.translatable("gui.krios_storage.filter.hint." + key).withColor(color & 0xFFFFFF);
    }

    /** What the line under the cursor says of itself; nothing when the cursor is on no line. */
    private List<Component> lineHint() {
        if (hoveredSlot == null || hoveredSlot.index >= StorageBalance.FILTER_LINES) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        boolean identical = menu.identical(hoveredSlot.index);
        if (hoveredSlot.hasItem()) {
            lines.add(hint(identical ? "takes_identical" : "takes_kind", COLOR_ACCENT));
        } else {
            lines.add(hint("set", COLOR_LABEL));
        }
        lines.add(hint(identical ? "to_kind" : "to_identical", COLOR_LABEL));
        return lines;
    }

    /** A line's hint goes under the tooltip of its model. */
    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        lines.addAll(lineHint());
        return lines;
    }

    /** The hint alone where the game shows no tooltip: an empty line, a stack in hand, the mark's legend. */
    private void renderHintAlone(GuiGraphics gui, int mouseX, int mouseY) {
        boolean itemTooltip = menu.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.hasItem();
        List<Component> hint = onLegend(mouseX, mouseY) ? List.of(hint("legend", COLOR_LABEL)) : lineHint();
        if (!itemTooltip && !hint.isEmpty()) {
            gui.renderComponentTooltip(font, hint, mouseX, mouseY);
        }
    }

    protected void drawButton(GuiGraphics gui, Button button, Component label, boolean selected, int mouseX, int mouseY) {
        boolean hover = button.contains(mouseX - leftPos, mouseY - topPos);
        gui.fill(button.x(), button.y(), button.x() + button.width(), button.y() + button.height(), 0xFF0C0E13);
        gui.fill(button.x() + 1, button.y() + 1, button.x() + button.width() - 1, button.y() + button.height() - 1,
                selected ? 0xFF000000 | COLOR_ACCENT_DIM : hover ? 0xFF323845 : 0xFF262B35);
        gui.drawString(font, label, button.x() + (button.width() - font.width(label)) / 2,
                button.y() + (button.height() - 8) / 2, selected || hover ? 0xFFE8EAF0 : COLOR_LABEL, false);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        super.render(gui, mouseX, mouseY, partialTick);
        // The identical mark: over the line's item (a slot draws it at z 100 + 150, a block's depth reaching
        // about 260), under a stack in hand (232 + 150). A line's model is one item: no count to cover.
        gui.pose().pushPose();
        gui.pose().translate(0, 0, 300);
        for (int line = 0; line < StorageBalance.FILTER_LINES; line++) {
            if (menu.identical(line)) {
                Slot slot = menu.slots.get(line);
                // In the slot's lower right corner, inside its cyan border: two bars, crisper than the font's glyph.
                int x = leftPos + slot.x + 9;
                int y = topPos + slot.y + 9;
                gui.fill(x, y, x + 7, y + 7, 0xFF10141B);
                gui.fill(x + 1, y + 2, x + 6, y + 3, 0xFF000000 | COLOR_ACCENT);
                gui.fill(x + 1, y + 4, x + 6, y + 5, 0xFF000000 | COLOR_ACCENT);
            }
        }
        gui.pose().popPose();
        renderTooltip(gui, mouseX, mouseY);
        renderHintAlone(gui, mouseX, mouseY);
        renderTerminalOverlays(gui, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isBooting()) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (isCloseCrossHit(mouseX, mouseY)) {
            onClose();
            return true;
        }
        for (Button candidate : buttons()) {
            if (candidate.contains(mouseX - leftPos, mouseY - topPos)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, candidate.id());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public List<Control> controls() {
        List<Control> controls = super.controls();
        controls.add(closeControl());
        for (int line = 0; line < StorageBalance.FILTER_LINES; line++) {
            Slot slot = menu.slots.get(line);
            controls.add(new Control("filter." + line, leftPos + slot.x + 8, topPos + slot.y + 8, menu.identical(line)));
        }
        return controls;
    }

    /** A button as a control, for the scenarios. */
    protected Control control(Button button, Boolean on) {
        return new Control(button.name(), leftPos + button.x() + button.width() / 2,
                topPos + button.y() + button.height() / 2, on);
    }

    @Override
    public Map<String, Object> readout() {
        Map<String, Object> out = super.readout();
        out.put("served", servedName().getString());
        out.put("voice", phraseKey(voice()));
        out.put("working", voiceWorking());
        StringJoiner filter = new StringJoiner(",");
        for (int line = 0; line < StorageBalance.FILTER_LINES; line++) {
            ItemStack model = menu.model(line);
            if (!model.isEmpty()) {
                filter.add(BuiltInRegistries.ITEM.getKey(model.getItem()).getPath() + (menu.identical(line) ? "=" : ""));
            }
        }
        out.put("filter", filter.toString());
        StringJoiner hint = new StringJoiner(",");
        for (Component line : lineHint()) {
            hint.add(phraseKey(line).replace("gui.krios_storage.filter.hint.", ""));
        }
        out.put("filterHint", hint.toString());
        return out;
    }
}
