package io.lakio.krios.core.integration.rehearsal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import io.lakio.krios.core.client.hud.CalibratorHint;
import io.lakio.krios.core.client.screen.KriosTerminalScreen.Control;
import io.lakio.krios.core.client.screen.NamedScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * What the Krios terminals give a client test mod (Rehearsal, optional and
 * never a dependency: it finds this class by the name a test run passes in
 * {@code -Drehearsal.extensions}, and calls these public methods by name,
 * JDK types only). In the jar it does nothing unless such a run asks for it.
 *
 * <p>It adds no knowledge of its own: every terminal of every Krios mod,
 * and any other {@link NamedScreen}, says what it shows
 * ({@link NamedScreen#readout()}) and names its controls
 * ({@link NamedScreen#controls()}). A test then reads a machine's state as
 * data and presses "panel.faces" or "codex" instead of a pixel that moves
 * with the layout. The Calibrator's hint, which is no screen, gives its
 * own readout under "hint".
 *
 * <pre>
 * state                      adds "krios": the open screen's readout and its controls, and the hint's
 * krios press &lt;control&gt;      a left click on that control, scrolled into view first when it needs to be
 * krios set &lt;control&gt; on|off  the same click, only when the toggle is not there yet
 * cursor point &lt;control&gt;     (Rehearsal's verb) the virtual cursor on that control, for a click or a drag
 * </pre>
 *
 * Client thread only.
 */
public final class TerminalExtension {

    /** The key of the state, and the first word of the verbs. */
    public String name() {
        return "krios";
    }

    public Map<String, Object> state() {
        Map<String, Object> out = new LinkedHashMap<>();
        NamedScreen terminal = terminal();
        out.put("open", terminal != null);
        out.put("hint", CalibratorHint.readout());
        if (terminal != null) {
            out.putAll(terminal.readout());
            Map<String, Object> controls = new LinkedHashMap<>();
            for (Control control : terminal.controls()) {
                controls.put(control.name(), control.on() == null ? "button" : control.on() ? "on" : "off");
            }
            out.put("controls", controls);
        }
        return out;
    }

    /** A verb starting with "krios"; null for any other, which is not ours. */
    public String run(List<String> words) {
        if (words.isEmpty() || !words.get(0).equals("krios")) {
            return null;
        }
        String usage = "krios takes: press <control> | set <control> on|off";
        if (words.size() < 3) {
            throw new IllegalArgumentException(usage);
        }
        NamedScreen terminal = terminal();
        if (terminal == null) {
            throw new IllegalArgumentException("no Krios terminal is open");
        }
        if (terminal.isBooting()) {
            throw new IllegalArgumentException("the terminal is still booting and would swallow the click: "
                    + "wait a few ticks after it opens");
        }
        // A row of a list that scrolls is brought into view first.
        terminal.reveal(words.get(2));
        Control control = find(terminal, words.get(2));
        switch (words.get(1)) {
            case "press" -> {
                if (words.size() != 3) {
                    throw new IllegalArgumentException(usage);
                }
                click(terminal, control);
                return "pressed " + control.name();
            }
            case "set" -> {
                if (words.size() != 4 || !(words.get(3).equals("on") || words.get(3).equals("off"))) {
                    throw new IllegalArgumentException(usage);
                }
                if (control.on() == null) {
                    throw new IllegalArgumentException(control.name() + " is a button, not a toggle: press it");
                }
                boolean wanted = words.get(3).equals("on");
                if (control.on() == wanted) {
                    return control.name() + " was already " + words.get(3);
                }
                click(terminal, control);
                return control.name() + " set " + words.get(3);
            }
            default -> throw new IllegalArgumentException(usage);
        }
    }

    /**
     * For Rehearsal's {@code cursor point <control>}: where the control is,
     * in GUI pixels of the screen, brought into view first; the next
     * {@code click} or {@code drag} then goes through the game's own input
     * path. Null while no Krios terminal is open (the name is not ours then).
     */
    public double[] point(String name) {
        NamedScreen terminal = terminal();
        if (terminal == null) {
            return null;
        }
        terminal.reveal(name);
        Control control = find(terminal, name);
        return new double[] {control.x(), control.y()};
    }

    private static NamedScreen terminal() {
        return Minecraft.getInstance().screen instanceof NamedScreen terminal ? terminal : null;
    }

    private static Control find(NamedScreen terminal, String name) {
        StringJoiner known = new StringJoiner(", ");
        for (Control control : terminal.controls()) {
            if (control.name().equals(name)) {
                return control;
            }
            known.add(control.name());
        }
        throw new IllegalArgumentException("this terminal has no control '" + name + "' (it has: " + known + ")");
    }

    /** The screen's own click handling, at the control's place: what the mouse would reach. */
    private static void click(NamedScreen terminal, Control control) {
        // A NamedScreen is the open screen: terminal() found it there.
        Screen screen = (Screen) terminal;
        screen.mouseClicked(control.x(), control.y(), 0);
        screen.mouseReleased(control.x(), control.y(), 0);
    }
}
