package io.lakio.krios.storage.client.screen;

import java.util.List;
import java.util.Map;

import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.menu.IndexerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The Storage Indexer's screen (mockup of 2026-12-06): the priority with
 * its minus and plus buttons, the block it gives to the network, its nine
 * filter lines, and on the rail the slots used and the kinds held.
 */
public class IndexerScreen extends PieceScreen<IndexerMenu> {

    private static final Button LOWER = new Button("priority.lower", 100, 24, 14, 14, IndexerMenu.BUTTON_LOWER);
    private static final Button RAISE = new Button("priority.raise", 142, 24, 14, 14, IndexerMenu.BUTTON_RAISE);
    private static final List<Button> BUTTONS = List.of(LOWER, RAISE);

    public IndexerScreen(IndexerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected List<Button> buttons() {
        return BUTTONS;
    }

    @Override
    protected void renderPiece(GuiGraphics gui, int mouseX, int mouseY) {
        gui.drawString(font, Component.translatable("gui.krios_storage.slots"), RAIL_X, 24, COLOR_LABEL, false);
        gui.drawString(font, menu.slotsUsed() + "/" + menu.slotCount(), RAIL_X, 34, 0xFF000000 | COLOR_TEXT, false);
        gui.drawString(font, Component.translatable("gui.krios_storage.kinds"), RAIL_X, 50, COLOR_LABEL, false);
        gui.drawString(font, Integer.toString(menu.kinds()), RAIL_X, 60, 0xFF000000 | COLOR_TEXT, false);

        gui.drawString(font, Component.translatable("gui.krios_storage.priority"), WORK_X, 27, COLOR_LABEL, false);
        drawButton(gui, LOWER, Component.literal("-"), false, mouseX, mouseY);
        gui.fill(113, 24, 143, 38, 0xFF0C0E13);
        String priority = Integer.toString(menu.priority());
        gui.drawString(font, priority, 128 - font.width(priority) / 2, 27, 0xFF000000 | COLOR_TEXT, false);
        drawButton(gui, RAISE, Component.literal("+"), false, mouseX, mouseY);

        Component served = Component.translatable("gui.krios_storage.indexer.stores_in").withColor(COLOR_LABEL & 0xFFFFFF)
                .append(servedName().copy().withColor(COLOR_TEXT));
        gui.drawString(font, served, WORK_X, 42, 0xFFFFFFFF, false);
        drawFilterTitle(gui, false);
    }

    private boolean filterEmpty() {
        for (int line = 0; line < StorageBalance.FILTER_LINES; line++) {
            if (!menu.model(line).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** No network or no inventory first: a storage that gives nothing. Then what its filter makes of it. */
    @Override
    protected Component voice() {
        if (menu.networkStatus() <= 0) {
            return Component.translatable("gui.krios_storage.indexer.status.no_core");
        }
        if (menu.slotCount() == 0) {
            return Component.translatable("gui.krios_storage.indexer.status.no_inventory");
        }
        return Component.translatable(filterEmpty() ? "gui.krios_storage.indexer.status.catch_all"
                : "gui.krios_storage.indexer.status.dedicated");
    }

    @Override
    protected boolean voiceWorking() {
        return menu.networkStatus() > 0 && menu.slotCount() > 0;
    }

    @Override
    public List<Control> controls() {
        List<Control> controls = super.controls();
        controls.add(control(LOWER, null));
        controls.add(control(RAISE, null));
        return controls;
    }

    @Override
    public Map<String, Object> readout() {
        Map<String, Object> out = super.readout();
        out.put("priority", menu.priority());
        out.put("slots", menu.slotsUsed() + "/" + menu.slotCount());
        out.put("kinds", menu.kinds());
        return out;
    }
}
