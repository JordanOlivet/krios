package io.lakio.krios.industry.client.screen;

import java.util.List;
import java.util.Map;

import io.lakio.krios.core.client.screen.AnnexPanel;
import io.lakio.krios.core.client.screen.StatsPanel;
import io.lakio.krios.industry.IndustryBalance;
import io.lakio.krios.industry.client.ZoneHologramState;
import io.lakio.krios.industry.machine.MachineTiers;
import io.lakio.krios.industry.machine.module.ModuleType;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigBlockEntity;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Quantum Mining Rig terminal (ADR-040, mockup 2026-12-01): the center
 * holds the progress line and its bar, the "remove fluids" box and the
 * Start/Pause button at the bottom, right above the voice line; the 3x3
 * buffer sits on the right like on every zone machine. The Zone annex on
 * the right gives the zone's size, the hologram eye and the button that
 * opens the zone map ({@link RigZoneMap}), an overlay above the terminal.
 */
public class QuantumMiningRigScreen extends ZoneMachineScreen<QuantumMiningRigMenu> {

    private static final int LEFT = 24;
    private static final int RIGHT = 168;
    private static final int PROGRESS_Y = 24;
    private static final int BAR_Y = 35;
    private static final int BAR_H = 6;
    private static final int FLUIDS_Y = 47;
    /** Room at the end of the bar for the percentage ("100 %"). */
    private static final int PERCENT_W = 30;
    private static final int START_W = RIGHT - LEFT;
    private static final int START_H = 14;
    private static final int START_X = LEFT;
    private static final int START_Y = 66;

    private final RigZoneAnnex zoneAnnex;
    private final RigZoneMap zoneMap;
    private final RigFilterAnnex filterAnnex;
    private final RigFilterWindow filterWindow;

    public QuantumMiningRigScreen(QuantumMiningRigMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        zoneAnnex = new RigZoneAnnex(menu);
        zoneMap = new RigZoneMap(menu, this::blocksPerSecond, this::clickButton);
        filterAnnex = new RigFilterAnnex(menu);
        filterWindow = new RigFilterWindow(menu, this::clickButton);
    }

    /** Whether one of the two overlays (zone map, filter) covers the terminal. */
    private boolean overlayOpen() {
        return zoneMap.isOpen() || filterWindow.isShown();
    }

    @Override
    protected AnnexPanel[] createExtraAnnexes() {
        return new AnnexPanel[] {zoneAnnex, filterAnnex};
    }

    @Override
    protected String voiceKey() {
        return "quantum_mining_rig";
    }

    /** Speed points that take effect: none off the network (modules are inert). */
    private int speedPoints() {
        return menu.networkLevel() > 0 ? modulePoints(ModuleType.SPEED) : 0;
    }

    /** Blocks a second: the zone budget at two wakes a second, times Speed. */
    private int blocksPerSecond() {
        int budget = IndustryBalance.ZONE_ACTIONS_BASE * MachineTiers.speedFactor(menu.getEffectiveTier());
        int units = IndustryBalance.rigWakeUnits(budget, speedPoints());
        return units / IndustryBalance.MINE_TIME_UNITS * 20 / IndustryBalance.ZONE_ACTIVE_DELAY_TICKS;
    }

    @Override
    protected StatsPanel createStatsPanel() {
        return new StatsPanel(
                new StatsPanel.Row(StatsPanel.Icon.SPEED,
                        () -> Component.literal(blocksPerSecond() + " /s"),
                        Component.translatable("gui.krios_industry.stats.mining_pace")),
                new StatsPanel.Row(StatsPanel.Icon.ENERGY_MULT,
                        () -> Component.literal("×" + String.format("%.2f",
                                IndustryBalance.efficiencyPermille(modulePoints(ModuleType.EFFICIENCY)) / 1000.0)),
                        Component.translatable("gui.krios_industry.stats.energy")),
                new StatsPanel.Row(StatsPanel.Icon.YIELD,
                        () -> lootingValue(modulePoints(ModuleType.YIELD), menu.getEffectiveTier()),
                        Component.translatable("gui.krios_industry.stats.fortune")),
                new StatsPanel.Row(StatsPanel.Icon.OUTPUT,
                        () -> Component.literal(menu.drawPerTick() + " E/t"),
                        Component.translatable("gui.krios_industry.stats.consumption")),
                new StatsPanel.Row(StatsPanel.Icon.ZONE,
                        () -> Component.literal(menu.sizeX() + "×" + menu.sizeZ()),
                        Component.translatable("gui.krios_industry.stats.zone")));
    }

    // --- Work area ---

    private Component progressLine() {
        return Component.translatable("gui.krios_industry.rig.progress",
                Math.min(menu.chunks(), menu.chunksDone() + (menu.done() ? 0 : 1)), menu.chunks(), menu.layer());
    }

    private Component startLabel() {
        return Component.translatable(menu.running() ? "gui.krios_industry.rig.pause"
                : menu.done() ? "gui.krios_industry.rig.restart" : "gui.krios_industry.rig.start");
    }

    @Override
    protected void renderWork(GuiGraphics gui) {
        int x = leftPos + LEFT;
        int right = leftPos + RIGHT;
        // Progress line: chunk n of N and the layer over the whole width (a deep layer
        // and two-digit chunks fill it), the percentage at the end of the bar below.
        gui.drawString(font, progressLine(), x, topPos + PROGRESS_Y, COLOR_TEXT, false);
        String percent = menu.progressPermille() / 10 + " %";
        int barRight = right - PERCENT_W;
        gui.drawString(font, percent, right - font.width(percent), topPos + BAR_Y - 1, COLOR_TEXT_DIM, false);
        int y = topPos + BAR_Y;
        gui.fill(x - 1, y - 1, barRight + 1, y + BAR_H + 1, 0xFF0C0E13);
        gui.fill(x, y, barRight, y + BAR_H, 0xFF262B35);
        int fill = (RIGHT - LEFT - PERCENT_W) * Math.min(1000, menu.progressPermille()) / 1000;
        if (fill > 0) {
            gui.fill(x, y, x + fill, y + BAR_H, 0xFF31D8FF);
            gui.fill(x + fill - 1, y, x + fill, y + BAR_H, 0xFF9FF0FF);
        }
        // Remove fluids: a check box and its label.
        boolean fluids = menu.removeFluids();
        y = topPos + FLUIDS_Y;
        drawButton(gui, x, y, BTN, true);
        if (fluids) {
            gui.fill(x + 2, y + 2, x + BTN - 2, y + BTN - 2, 0xFF5FE09A);
        }
        gui.drawString(font, Component.translatable("gui.krios_industry.rig.fluids"), x + BTN + 4, y + 1,
                fluids ? COLOR_TEXT : COLOR_TEXT_DIM, false);
        // Start / Pause, the last action, right above the voice line.
        drawButton(gui, leftPos + START_X, topPos + START_Y, START_W, true);
        gui.fill(leftPos + START_X + 1, topPos + START_Y + 1, leftPos + START_X + START_W - 1,
                topPos + START_Y + START_H - 1, menu.running() ? 0xFF3A2F1B : 0xFF1B3A2F);
        gui.drawCenteredString(font, startLabel(), leftPos + START_X + START_W / 2, topPos + START_Y + 3,
                menu.running() ? 0xFF000000 | COLOR_ENERGY : 0xFF5FE09A);
    }

    private boolean fluidsHit(double mouseX, double mouseY) {
        return hit(mouseX, mouseY, LEFT, FLUIDS_Y, RIGHT - LEFT, BTN);
    }

    private boolean eyeHit(double mouseX, double mouseY) {
        AnnexPanel.stack(annexPanels());
        return zoneAnnex.eyeHit(leftPos, topPos, imageWidth, mouseX, mouseY);
    }

    private boolean editHit(double mouseX, double mouseY) {
        AnnexPanel.stack(annexPanels());
        return zoneAnnex.editHit(leftPos, topPos, imageWidth, mouseX, mouseY);
    }

    private boolean filterEditHit(double mouseX, double mouseY) {
        AnnexPanel.stack(annexPanels());
        return filterAnnex.editHit(leftPos, topPos, imageWidth, mouseX, mouseY);
    }

    private boolean startHit(double mouseX, double mouseY) {
        return hit(mouseX, mouseY, START_X, START_Y, START_W, START_H);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        if (overlayOpen()) {
            // Under the overlay nothing is hovered: no slot tooltip pokes through it.
            super.render(gui, -1, -1, partialTick);
            zoneMap.render(gui, font, width, height, terminalStatus(), mouseX, mouseY);
            filterWindow.render(gui, font, width, height, terminalStatus(), mouseX, mouseY);
            return;
        }
        super.render(gui, mouseX, mouseY, partialTick);
        if (filterWindow.isPicking()) {
            // The filter window waits behind: a banner over the title says what the next click does.
            gui.pose().pushPose();
            gui.pose().translate(0, 0, 400);
            gui.fill(leftPos, topPos, leftPos + imageWidth, topPos + 18, 0xFF1B202A);
            gui.fill(leftPos, topPos + 17, leftPos + imageWidth, topPos + 18, 0xFFFFB03A);
            gui.drawCenteredString(font, Component.translatable("gui.krios_industry.rig_filter.picking"),
                    leftPos + imageWidth / 2, topPos + 5, 0xFFFFB03A);
            gui.pose().popPose();
            return;
        }
        if (filterEditHit(mouseX, mouseY)) {
            gui.renderComponentTooltip(font, List.of(Component.translatable("gui.krios_industry.rig.filter_edit"),
                    Component.translatable("gui.krios_industry.rig.filter_edit_hint").withStyle(ChatFormatting.GRAY)),
                    mouseX, mouseY);
        } else if (editHit(mouseX, mouseY)) {
            gui.renderComponentTooltip(font, List.of(Component.translatable("gui.krios_industry.rig.zone_edit"),
                    Component.translatable("gui.krios_industry.rig.zone_edit_hint").withStyle(ChatFormatting.GRAY)),
                    mouseX, mouseY);
        } else if (eyeHit(mouseX, mouseY)) {
            renderEyeTooltip(gui, mouseX, mouseY);
        } else if (fluidsHit(mouseX, mouseY)) {
            gui.renderComponentTooltip(font, List.of(
                    Component.translatable(menu.removeFluids() ? "gui.krios_industry.rig.fluids_on"
                            : "gui.krios_industry.rig.fluids_off"),
                    Component.translatable("gui.krios_industry.rig.fluids_hint").withStyle(ChatFormatting.GRAY)),
                    mouseX, mouseY);
        } else if (startHit(mouseX, mouseY)) {
            gui.renderComponentTooltip(font, List.of(startLabel(),
                    Component.translatable("gui.krios_industry.rig.start_hint").withStyle(ChatFormatting.GRAY)),
                    mouseX, mouseY);
        }
    }

    /**
     * A click while the filter window waits for a pick: a slot holding a
     * block gives its block (the item stays where it is), a click off the
     * slots cancels, a slot holding anything else is ignored.
     */
    private void pickClick(double mouseX, double mouseY) {
        for (net.minecraft.world.inventory.Slot slot : menu.slots) {
            if (slot.isActive() && mouseX >= leftPos + slot.x && mouseX < leftPos + slot.x + 16
                    && mouseY >= topPos + slot.y && mouseY < topPos + slot.y + 16) {
                if (slot.getItem().getItem() instanceof net.minecraft.world.item.BlockItem blockItem) {
                    filterWindow.pick(blockItem.getBlock());
                }
                return;
            }
        }
        filterWindow.pick(null);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (filterWindow.isPicking()) {
            if (button == 0) {
                pickClick(mouseX, mouseY);
            }
            return true;
        }
        if (zoneMap.click(width, height, mouseX, mouseY, button)
                || filterWindow.click(width, height, mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            if (editHit(mouseX, mouseY)) {
                zoneMap.open();
                return true;
            }
            if (filterEditHit(mouseX, mouseY)) {
                filterWindow.open();
                return true;
            }
            if (eyeHit(mouseX, mouseY)) {
                toggleEye();
                return true;
            }
            if (fluidsHit(mouseX, mouseY)) {
                clickButton(QuantumMiningRigBlockEntity.BUTTON_FLUIDS);
                return true;
            }
            if (startHit(mouseX, mouseY)) {
                clickButton(QuantumMiningRigBlockEntity.BUTTON_START_PAUSE);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (zoneMap.drag(width, height, mouseX, mouseY, dragX, dragY) || filterWindow.isOpen()) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (zoneMap.release() || filterWindow.isOpen()) {
            // The release of a pick's click is swallowed too: the slot under it must not react.
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (zoneMap.scroll(width, height, mouseX, mouseY, scrollY)
                || filterWindow.scroll(width, height, mouseX, mouseY, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (zoneMap.key(keyCode) || filterWindow.key(keyCode)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        zoneMap.close();
        filterWindow.close();
        super.removed();
    }

    /** An open overlay covers the whole screen: recipe viewers step aside. */
    @Override
    public List<Rect2i> extraAreas() {
        return overlayOpen() ? List.of(new Rect2i(0, 0, width, height)) : super.extraAreas();
    }

    @Override
    public void reveal(String control) {
        filterWindow.reveal(control, height);
    }

    // --- Controls and readout (ADR-033) ---

    @Override
    public List<Control> controls() {
        List<Control> list = super.controls();
        if (overlayOpen()) {
            list.addAll(zoneMap.controls(width, height));
            list.addAll(filterWindow.controls(width, height));
            return list;
        }
        list.add(new Control("start", leftPos + START_X + START_W / 2, topPos + START_Y + START_H / 2,
                menu.running()));
        list.add(new Control("fluids", leftPos + LEFT + BTN / 2, topPos + FLUIDS_Y + BTN / 2, menu.removeFluids()));
        AnnexPanel.stack(annexPanels());
        int[] eye = zoneAnnex.eyeRect(leftPos, topPos, imageWidth);
        if (eye != null) {
            list.add(new Control("hologram", eye[0] + eye[2] / 2, eye[1] + eye[3] / 2,
                    ZoneHologramState.isPinned(menu.machinePos())));
        }
        int[] edit = zoneAnnex.editRect(leftPos, topPos, imageWidth);
        if (edit != null) {
            list.add(new Control("zone.edit", edit[0] + edit[2] / 2, edit[1] + edit[3] / 2, zoneMap.isOpen()));
        }
        int[] filterEdit = filterAnnex.editRect(leftPos, topPos, imageWidth);
        if (filterEdit != null) {
            list.add(new Control("filter.edit", filterEdit[0] + filterEdit[2] / 2, filterEdit[1] + filterEdit[3] / 2,
                    filterWindow.isOpen()));
        }
        return list;
    }

    @Override
    public Map<String, Object> readout() {
        Map<String, Object> out = super.readout();
        out.put("running", menu.running());
        out.put("done", menu.done());
        out.put("removeFluids", menu.removeFluids());
        out.put("chunksDone", menu.chunksDone());
        out.put("chunks", menu.chunks());
        out.put("layer", menu.layer());
        out.put("progressPermille", menu.progressPermille());
        out.put("zone", menu.sizeX() + "x" + menu.sizeZ() + " y" + menu.minY() + ".." + menu.maxY());
        out.put("chunksLoaded", menu.chunksLoaded());
        out.put("zonemap", zoneMap.readout());
        out.put("filterSize", menu.filterSize());
        out.put("filter", filterWindow.readout());
        return out;
    }

    // --- Voice ---

    @Override
    protected Component idlePhrase(int stateCode) {
        String base = "gui.krios_industry.voice.quantum_mining_rig.";
        return switch (stateCode) {
            case QuantumMiningRigBlockEntity.STATE_WAITING_ORDER -> Component.translatable(base + "waiting_order");
            case QuantumMiningRigBlockEntity.STATE_PAUSED -> Component.translatable(base + "paused");
            case QuantumMiningRigBlockEntity.STATE_WAITING_CHUNKS -> Component.translatable(base + "waiting_chunks",
                    menu.chunks() - menu.chunksDone());
            case QuantumMiningRigBlockEntity.STATE_DONE -> Component.translatable(base + "done");
            default -> null;
        };
    }
}
