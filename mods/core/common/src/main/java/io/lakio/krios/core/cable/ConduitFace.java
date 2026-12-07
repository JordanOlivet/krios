package io.lakio.krios.core.cable;

import net.minecraft.util.StringRepresentable;

/**
 * What a face of a mounted conduit shows (ADR-055): nothing, an arm to the
 * neighbouring network block, or a piece. Three states on six faces make
 * the block's 729 states.
 */
public enum ConduitFace implements StringRepresentable {
    NONE("none"),
    LINK("link"),
    PIECE("piece");

    private final String name;

    ConduitFace(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
