package io.lakio.krios.storage.client.screen;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.lakio.krios.storage.menu.TransceiverMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The Quantum Transceiver's screen (mockup of 2026-12-06): a two-part
 * switch for the mode, the ON/OFF button beside it, the block it serves,
 * its nine filter lines, and on the rail its rate and the cost of an item.
 */
public class TransceiverScreen extends PieceScreen<TransceiverMenu> {

    private static final Button INPUT = new Button("mode.input", 46, 24, 56, 14, TransceiverMenu.BUTTON_INPUT);
    private static final Button OUTPUT = new Button("mode.output", 101, 24, 56, 14, TransceiverMenu.BUTTON_OUTPUT);
    private static final Button ENABLED = new Button("enabled", 162, 24, 46, 14, TransceiverMenu.BUTTON_ENABLED);
    private static final List<Button> BUTTONS = List.of(INPUT, OUTPUT, ENABLED);

    public TransceiverScreen(TransceiverMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected List<Button> buttons() {
        return BUTTONS;
    }

    @Override
    protected void renderPiece(GuiGraphics gui, int mouseX, int mouseY) {
        gui.drawString(font, Component.translatable("gui.krios_storage.rate"), RAIL_X, 24, COLOR_LABEL, false);
        gui.drawString(font, rate(), RAIL_X, 34, 0xFF000000 | COLOR_ACCENT, false);
        gui.drawString(font, Component.translatable("gui.krios_storage.cost"), RAIL_X, 50, COLOR_LABEL, false);
        gui.drawString(font, Component.translatable("gui.krios_storage.cost.value", cost()), RAIL_X, 60,
                0xFF000000 | COLOR_ENERGY, false);

        drawButton(gui, INPUT, Component.translatable("gui.krios_storage.mode.input"), !menu.isOutput(), mouseX, mouseY);
        drawButton(gui, OUTPUT, Component.translatable("gui.krios_storage.mode.output"), menu.isOutput(), mouseX, mouseY);
        drawButton(gui, ENABLED, Component.translatable(menu.isEnabled() ? "gui.krios_storage.enabled.on"
                : "gui.krios_storage.enabled.off"), false, mouseX, mouseY);
        // The lamp of the ON/OFF button: amber while the piece is on.
        gui.fill(ENABLED.x() + 4, ENABLED.y() + 5, ENABLED.x() + 8, ENABLED.y() + 9,
                menu.isEnabled() ? 0xFF000000 | COLOR_ENERGY : 0xFF000000 | COLOR_TEXT_DIM);

        Component served = Component.translatable(menu.isOutput() ? "gui.krios_storage.transceiver.pushes_to"
                : "gui.krios_storage.transceiver.draws_from").withColor(COLOR_LABEL & 0xFFFFFF)
                .append(servedName().copy().withColor(COLOR_TEXT));
        gui.drawString(font, served, WORK_X, 42, 0xFFFFFFFF, false);
        drawFilterTitle(gui, menu.isOutput());
    }

    private Component rate() {
        int rate = menu.itemsPerSecond();
        return rate < 0 ? Component.translatable("gui.krios_storage.rate.no_limit")
                : Component.translatable("gui.krios_storage.rate.value", rate);
    }

    /** The cost of one item in E, with the decimals it needs and no more. */
    private String cost() {
        int milli = menu.costMilli();
        if (milli % 1000 == 0) {
            return Integer.toString(milli / 1000);
        }
        return String.format(Locale.ROOT, "%.3f", milli / 1000.0).replaceAll("0+$", "");
    }

    @Override
    protected Component voice() {
        return menu.status().line();
    }

    @Override
    protected boolean voiceWorking() {
        return menu.status().working();
    }

    @Override
    public List<Control> controls() {
        List<Control> controls = super.controls();
        controls.add(control(INPUT, !menu.isOutput()));
        controls.add(control(OUTPUT, menu.isOutput()));
        controls.add(control(ENABLED, menu.isEnabled()));
        return controls;
    }

    @Override
    public Map<String, Object> readout() {
        Map<String, Object> out = super.readout();
        out.put("mode", menu.isOutput() ? "output" : "input");
        out.put("enabled", menu.isEnabled());
        out.put("rate", menu.itemsPerSecond());
        out.put("cost", cost());
        return out;
    }
}
