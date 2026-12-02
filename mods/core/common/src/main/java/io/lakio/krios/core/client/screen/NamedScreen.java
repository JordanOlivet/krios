package io.lakio.krios.core.client.screen;

import java.util.List;
import java.util.Map;

import io.lakio.krios.core.client.screen.KriosTerminalScreen.Control;

/**
 * A Krios screen that says what it shows and names its controls (ADR-033),
 * so a client test reads it as data and presses "panel.faces" instead of a
 * pixel that moves with the layout. Every terminal is one; so is a screen
 * that is no terminal, such as the one that places the Calibrator's hint.
 */
public interface NamedScreen {

    /** The controls by name, each with the point (screen space) where a click lands on it. */
    List<Control> controls();

    /** What the screen shows, as data: JDK types only, keys in display order. */
    Map<String, Object> readout();

    /** Brings a control into view when the screen has it out of view; nothing to do by default. */
    default void reveal(String control) {
    }

    /** True while the screen would swallow a click (a terminal's boot flicker). */
    default boolean isBooting() {
        return false;
    }
}
