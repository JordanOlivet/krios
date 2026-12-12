package io.lakio.krios.storage.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.jetbrains.annotations.Nullable;

/**
 * The filter of a piece: a fixed number of lines, each a model item and
 * the way it is read. A line with no model names nothing; a filter whose
 * lines are all empty is an empty filter, which each piece reads its own
 * way (an input draws everything, an output nothing, a storage accepts
 * everything).
 */
public final class Filter<S> {

    private final List<S> models;
    private final FilterMode[] modes;

    public Filter(int lines) {
        models = new ArrayList<>(Collections.nCopies(lines, null));
        modes = new FilterMode[lines];
        java.util.Arrays.fill(modes, FilterMode.KIND);
    }

    public int lines() {
        return modes.length;
    }

    @Nullable
    public S model(int line) {
        return models.get(line);
    }

    public FilterMode mode(int line) {
        return modes[line];
    }

    /** Sets the line's model; null empties the line. Its mode is kept. */
    public void setModel(int line, @Nullable S model) {
        models.set(line, model);
    }

    public void setMode(int line, FilterMode mode) {
        modes[line] = mode;
    }

    /** Switches the line between its two modes. */
    public void toggleMode(int line) {
        modes[line] = modes[line] == FilterMode.KIND ? FilterMode.IDENTICAL : FilterMode.KIND;
    }

    public boolean isEmpty() {
        for (S model : models) {
            if (model != null) {
                return false;
            }
        }
        return true;
    }

    /** A line names the item. Always false for an empty filter. */
    public boolean names(S item, ItemTraits<S> traits) {
        for (int line = 0; line < modes.length; line++) {
            S model = models.get(line);
            if (model == null) {
                continue;
            }
            boolean match = modes[line] == FilterMode.KIND ? traits.sameKind(model, item) : traits.identical(model, item);
            if (match) {
                return true;
            }
        }
        return false;
    }
}
