package io.lakio.krios.industry.client.screen;

import io.lakio.krios.core.client.screen.AnnexPanel;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigMenu;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The Rig's Filter annex (mockup 2026-12-01), docked right under the Zone
 * annex: how many entries the filter holds, what happens to the rest, and
 * the button that opens the filter window.
 */
final class RigFilterAnnex extends AnnexPanel {

    private static final int WIDTH = 100;
    private static final int EDIT_Y = 27;
    private static final int EDIT_H = 12;
    /** Open state for the session, shared by every Rig terminal. */
    private static boolean expanded = true;

    private final QuantumMiningRigMenu menu;

    RigFilterAnnex(QuantumMiningRigMenu menu) {
        super(Side.RIGHT, "gui.krios_industry.filter.title", expanded);
        this.menu = menu;
    }

    @Override
    protected void onToggle(boolean open) {
        expanded = open;
    }

    /** Wide enough for the longer of its lines in the current language. */
    private int width = WIDTH;

    @Override
    protected void layout(Font font) {
        width = Math.max(WIDTH, Math.max(
                font.width(Component.translatable("gui.krios_industry.rig_filter.rest_stays")),
                font.width(Component.translatable("gui.krios_industry.rig_filter.mines_all"))));
    }

    @Override
    protected int contentWidth() {
        return width;
    }

    @Override
    protected int contentHeight() {
        return EDIT_Y + EDIT_H + 2;
    }

    @Override
    protected void renderContent(GuiGraphics gui, Font font, int x, int y, int mouseX, int mouseY) {
        int width = effectiveContentWidth();
        int size = menu.filterSize();
        gui.drawString(font, Component.translatable("gui.krios_industry.rig_filter.entries", size), x, y + 3,
                0xFFE8EAF0, false);
        gui.drawString(font, Component.translatable(size == 0 ? "gui.krios_industry.rig_filter.mines_all"
                : "gui.krios_industry.rig_filter.rest_stays"), x, y + 15, 0xFFA9AFBD, false);
        boolean hover = mouseX >= x && mouseX < x + width && mouseY >= y + EDIT_Y && mouseY < y + EDIT_Y + EDIT_H;
        gui.fill(x, y + EDIT_Y, x + width, y + EDIT_Y + EDIT_H, 0xFF0C0E13);
        gui.fill(x + 1, y + EDIT_Y + 1, x + width - 1, y + EDIT_Y + EDIT_H - 1, hover ? 0xFF34404F : 0xFF262B35);
        gui.drawCenteredString(font, Component.translatable("gui.krios_industry.rig.filter_edit"), x + width / 2,
                y + EDIT_Y + 2, 0xFFE8EAF0);
    }

    @Override
    protected void drawTabIcon(GuiGraphics gui, int x, int y) {
        // A funnel.
        int c = 0xFF31D8FF;
        gui.fill(x, y + 1, x + 8, y + 2, c);
        gui.fill(x + 1, y + 2, x + 7, y + 3, c);
        gui.fill(x + 2, y + 3, x + 6, y + 4, c);
        gui.fill(x + 3, y + 4, x + 5, y + 8, c);
    }

    /** The "set the filter" button: {x, y, w, h}, or null while collapsed. Call after a stack. */
    int[] editRect(int leftPos, int topPos, int imageWidth) {
        if (!isOpen()) {
            return null;
        }
        return new int[] {contentX(leftPos, imageWidth), contentY(topPos) + EDIT_Y, effectiveContentWidth(), EDIT_H};
    }

    boolean editHit(int leftPos, int topPos, int imageWidth, double mouseX, double mouseY) {
        return RigZoneAnnex.hit(editRect(leftPos, topPos, imageWidth), mouseX, mouseY);
    }
}
