package io.lakio.krios.industry.client.screen;

import java.util.List;
import java.util.Map;

import io.lakio.krios.core.client.screen.StatsPanel;
import io.lakio.krios.industry.IndustryBalance;
import io.lakio.krios.industry.client.ZoneHologramState;
import io.lakio.krios.industry.machine.MachineTiers;
import io.lakio.krios.industry.machine.module.ModuleType;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigBlockEntity;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Quantum Mining Rig terminal (ADR-040, mockup 2026-12-01): the center
 * holds the progress line and its bar, the "remove fluids" box and the
 * Start/Pause button at the bottom, right above the voice line; the 3x3
 * buffer sits on the right like on every zone machine. Until the Zone
 * annex arrives with the zone map, the zone's size and the hologram eye sit
 * in the center.
 */
public class QuantumMiningRigScreen extends ZoneMachineScreen<QuantumMiningRigMenu> {

    private static final int LEFT = 24;
    private static final int RIGHT = 168;
    private static final int PROGRESS_Y = 24;
    private static final int BAR_Y = 35;
    private static final int BAR_H = 6;
    private static final int FLUIDS_Y = 46;
    private static final int ZONE_Y = 59;
    private static final int RIG_EYE_X = RIGHT - EYE_W;
    /** The eye shares the fluids row: the zone line needs the full width. */
    private static final int EYE_Y = FLUIDS_Y;
    private static final int START_W = 64;
    private static final int START_H = 12;
    private static final int START_X = (LEFT + RIGHT - START_W) / 2;
    private static final int START_Y = 71;

    public QuantumMiningRigScreen(QuantumMiningRigMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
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
        // Progress line: chunk n of N and the layer, the percentage on the right.
        gui.drawString(font, progressLine(), x, topPos + PROGRESS_Y, COLOR_TEXT, false);
        String percent = menu.progressPermille() / 10 + " %";
        gui.drawString(font, percent, right - font.width(percent), topPos + PROGRESS_Y, COLOR_TEXT_DIM, false);
        int y = topPos + BAR_Y;
        gui.fill(x - 1, y - 1, right + 1, y + BAR_H + 1, 0xFF0C0E13);
        gui.fill(x, y, right, y + BAR_H, 0xFF262B35);
        int fill = (RIGHT - LEFT) * Math.min(1000, menu.progressPermille()) / 1000;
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
        // Zone: its size and heights, the hologram eye.
        gui.drawString(font, Component.translatable("gui.krios_industry.rig.zone",
                menu.sizeX(), menu.sizeZ(), menu.minY(), menu.maxY()), x, topPos + ZONE_Y + 1, COLOR_TEXT_DIM, false);
        renderEye(gui, RIG_EYE_X, EYE_Y);
        // Start / Pause, the last action, right above the voice line.
        drawButton(gui, leftPos + START_X, topPos + START_Y, START_W, true);
        gui.fill(leftPos + START_X + 1, topPos + START_Y + 1, leftPos + START_X + START_W - 1,
                topPos + START_Y + START_H - 1, menu.running() ? 0xFF3A2F1B : 0xFF1B3A2F);
        gui.drawCenteredString(font, startLabel(), leftPos + START_X + START_W / 2, topPos + START_Y + 2,
                menu.running() ? 0xFF000000 | COLOR_ENERGY : 0xFF5FE09A);
    }

    private boolean fluidsHit(double mouseX, double mouseY) {
        return hit(mouseX, mouseY, LEFT, FLUIDS_Y, RIGHT - LEFT - EYE_W - 4, BTN);
    }

    private boolean eyeHit(double mouseX, double mouseY) {
        return hit(mouseX, mouseY, RIG_EYE_X, EYE_Y, EYE_W, BTN);
    }

    private boolean startHit(double mouseX, double mouseY) {
        return hit(mouseX, mouseY, START_X, START_Y, START_W, START_H);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        super.render(gui, mouseX, mouseY, partialTick);
        if (eyeHit(mouseX, mouseY)) {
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

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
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

    // --- Controls and readout (ADR-033) ---

    @Override
    public List<Control> controls() {
        List<Control> list = super.controls();
        list.add(new Control("start", leftPos + START_X + START_W / 2, topPos + START_Y + START_H / 2,
                menu.running()));
        list.add(new Control("fluids", leftPos + LEFT + BTN / 2, topPos + FLUIDS_Y + BTN / 2, menu.removeFluids()));
        list.add(new Control("hologram", leftPos + RIG_EYE_X + EYE_W / 2, topPos + EYE_Y + BTN / 2,
                ZoneHologramState.isPinned(menu.machinePos())));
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
