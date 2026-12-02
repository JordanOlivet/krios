package io.lakio.krios.core.client.hud;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.lakio.krios.core.client.ClientPrefs;
import io.lakio.krios.core.client.screen.KriosTerminalScreen;
import io.lakio.krios.core.client.screen.KriosTerminalScreen.Control;
import io.lakio.krios.core.client.screen.NamedScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Where the player places the Calibrator's hint (ADR-043): the frame is
 * shown with a sample of its text and dragged with the mouse; a box hides
 * the hint and a button puts it back in its default corner. The world and
 * the rest of the HUD stay in view behind, since the point is to find a
 * place that covers nothing. Every change is saved as it is made.
 */
public class CalibratorHintScreen extends Screen implements NamedScreen {

    private static final int BUTTON_WIDTH_PX = 98;
    private static final int BUTTON_HEIGHT_PX = 20;

    private final CalibratorHint.Content sample = CalibratorHint.sample();
    private HudPlacement placement;
    private Checkbox shown;
    private Button reset;
    private Button done;
    private boolean dragging;
    /** The grabbed point, from the frame's top left corner. */
    private int grabX;
    private int grabY;

    public CalibratorHintScreen() {
        super(Component.translatable("gui.krios_core.calibrator_hint.title"));
    }

    @Override
    protected void init() {
        placement = ClientPrefs.calibratorHintPlacement();
        int centerX = width / 2;
        int centerY = height / 2;
        Component label = Component.translatable("gui.krios_core.calibrator_hint.shown");
        shown = addRenderableWidget(Checkbox.builder(label, font)
                .pos(0, centerY - 8)
                .selected(ClientPrefs.calibratorHintShown())
                .onValueChange((box, value) -> ClientPrefs.setCalibratorHintShown(value))
                .build());
        shown.setX(centerX - shown.getWidth() / 2);
        reset = addRenderableWidget(Button.builder(
                Component.translatable("gui.krios_core.calibrator_hint.reset"), button -> place(HudPlacement.DEFAULT))
                .bounds(centerX - BUTTON_WIDTH_PX - 2, centerY + 18, BUTTON_WIDTH_PX, BUTTON_HEIGHT_PX).build());
        done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(centerX + 2, centerY + 18, BUTTON_WIDTH_PX, BUTTON_HEIGHT_PX).build());
    }

    /** No blur and a light veil only: what the hint may cover has to stay readable. */
    @Override
    public void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        gui.fill(0, 0, width, height, 0x60000000);
        gui.drawCenteredString(font, title, width / 2, height / 2 - 34, 0xFF000000 | KriosTerminalScreen.COLOR_ACCENT);
        gui.drawCenteredString(font, Component.translatable("gui.krios_core.calibrator_hint.how"),
                width / 2, height / 2 - 22, 0xFF000000 | KriosTerminalScreen.COLOR_TEXT);
        CalibratorHint.draw(gui, font, sample, placement);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // The widgets first: a frame dropped over a button must not lock the player out of it.
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int left = frameLeft();
        int top = frameTop();
        if (button == 0 && mouseX >= left && mouseX < left + frameWidth()
                && mouseY >= top && mouseY < top + frameHeight()) {
            dragging = true;
            grabX = (int) mouseX - left;
            grabY = (int) mouseY - top;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            placement = HudPlacement.at((int) mouseX - grabX, (int) mouseY - grabY,
                    frameWidth(), frameHeight(), width, height);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            place(placement);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void place(HudPlacement chosen) {
        placement = chosen;
        ClientPrefs.setCalibratorHintPlacement(chosen);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int frameWidth() {
        return CalibratorHint.width(font, sample);
    }

    private int frameHeight() {
        return CalibratorHint.height(sample);
    }

    private int frameLeft() {
        return placement.left(width, frameWidth());
    }

    private int frameTop() {
        return placement.top(height, frameHeight());
    }

    @Override
    public List<Control> controls() {
        return List.of(
                new Control("hint.frame", frameLeft() + frameWidth() / 2, frameTop() + frameHeight() / 2, null),
                new Control("hint.shown", shown.getX() + 8, shown.getY() + 8, shown.selected()),
                new Control("hint.reset", reset.getX() + BUTTON_WIDTH_PX / 2, reset.getY() + BUTTON_HEIGHT_PX / 2,
                        null),
                new Control("hint.done", done.getX() + BUTTON_WIDTH_PX / 2, done.getY() + BUTTON_HEIGHT_PX / 2, null));
    }

    @Override
    public Map<String, Object> readout() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("title", title.getString());
        out.put("place", placement.serialize());
        out.put("left", frameLeft());
        out.put("top", frameTop());
        out.put("shown", shown.selected());
        return out;
    }
}
