package io.lakio.krios.industry.client.screen;

import io.lakio.krios.core.client.screen.AnnexPanel;
import io.lakio.krios.industry.client.ZoneHologramState;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigMenu;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The Rig's Zone annex (mockup 2026-12-01), docked right above the faces:
 * the zone's size, the chunks the server holds of it, the hologram eye, and
 * the button that opens the zone map. The screen handles the clicks on its
 * content through {@link #eyeHit} and {@link #editHit}.
 */
final class RigZoneAnnex extends AnnexPanel {

    private static final int WIDTH = 100;
    private static final int EYE_Y = 1;
    private static final int CHUNKS_Y = 14;
    private static final int EDIT_Y = 27;
    private static final int EDIT_H = 12;
    /** Open state for the session, shared by every Rig terminal. */
    private static boolean expanded = true;

    private final QuantumMiningRigMenu menu;

    RigZoneAnnex(QuantumMiningRigMenu menu) {
        super(Side.RIGHT, "gui.krios_industry.zone.title", expanded);
        this.menu = menu;
    }

    @Override
    protected void onToggle(boolean open) {
        expanded = open;
    }

    @Override
    protected int contentWidth() {
        return WIDTH;
    }

    @Override
    protected int contentHeight() {
        return EDIT_Y + EDIT_H + 2;
    }

    @Override
    protected void renderContent(GuiGraphics gui, Font font, int x, int y, int mouseX, int mouseY) {
        int width = effectiveContentWidth();
        gui.drawString(font, Component.translatable("gui.krios_industry.zone_map.size", menu.sizeX(), menu.sizeZ(),
                menu.maxY() - menu.minY() + 1), x, y + 3, 0xFFE8EAF0, false);
        ZoneMachineScreen.drawEye(gui, x + width - ZoneMachineScreen.EYE_W, y + EYE_Y + 1,
                ZoneHologramState.isPinned(menu.machinePos()));
        gui.drawString(font, Component.translatable("gui.krios_industry.zone_map.chunks", menu.chunksLoaded(),
                menu.chunks()), x, y + CHUNKS_Y + 1, 0xFFA9AFBD, false);
        boolean hover = mouseX >= x && mouseX < x + width && mouseY >= y + EDIT_Y && mouseY < y + EDIT_Y + EDIT_H;
        gui.fill(x, y + EDIT_Y, x + width, y + EDIT_Y + EDIT_H, 0xFF0C0E13);
        gui.fill(x + 1, y + EDIT_Y + 1, x + width - 1, y + EDIT_Y + EDIT_H - 1, hover ? 0xFF34404F : 0xFF262B35);
        gui.drawCenteredString(font, Component.translatable("gui.krios_industry.rig.zone_edit"), x + width / 2,
                y + EDIT_Y + 2, 0xFFE8EAF0);
    }

    @Override
    protected void drawTabIcon(GuiGraphics gui, int x, int y) {
        // A dashed square: the zone seen from above.
        for (int i = 0; i < 8; i += 2) {
            gui.fill(x + i, y, x + i + 1, y + 1, 0xFF31D8FF);
            gui.fill(x + i + 1, y + 7, x + i + 2, y + 8, 0xFF31D8FF);
            gui.fill(x, y + i + 1, x + 1, y + i + 2, 0xFF31D8FF);
            gui.fill(x + 7, y + i, x + 8, y + i + 1, 0xFF31D8FF);
        }
    }

    /** Eye of the hologram: {x, y, w, h} in screen pixels, or null while collapsed. Call after a stack. */
    int[] eyeRect(int leftPos, int topPos, int imageWidth) {
        if (!isOpen()) {
            return null;
        }
        int x = contentX(leftPos, imageWidth) + effectiveContentWidth() - ZoneMachineScreen.EYE_W;
        return new int[] {x, contentY(topPos) + EYE_Y + 1, ZoneMachineScreen.EYE_W, ZoneMachineScreen.BTN};
    }

    /** The "set the zone" button: {x, y, w, h}, or null while collapsed. Call after a stack. */
    int[] editRect(int leftPos, int topPos, int imageWidth) {
        if (!isOpen()) {
            return null;
        }
        return new int[] {contentX(leftPos, imageWidth), contentY(topPos) + EDIT_Y, effectiveContentWidth(), EDIT_H};
    }

    static boolean hit(int[] rect, double mouseX, double mouseY) {
        return rect != null && mouseX >= rect[0] && mouseX < rect[0] + rect[2]
                && mouseY >= rect[1] && mouseY < rect[1] + rect[3];
    }

    boolean eyeHit(int leftPos, int topPos, int imageWidth, double mouseX, double mouseY) {
        return hit(eyeRect(leftPos, topPos, imageWidth), mouseX, mouseY);
    }

    boolean editHit(int leftPos, int topPos, int imageWidth, double mouseX, double mouseY) {
        return hit(editRect(leftPos, topPos, imageWidth), mouseX, mouseY);
    }
}
