package io.lakio.krios.storage.piece;

import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.storage.Constants;
import io.lakio.krios.storage.menu.ConsoleMenu;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;

/**
 * The Storage Console as a piece on the conduit (wave 1 of the design): the
 * screen that shows the network's whole storage, to take from it and put
 * into it. It has no setting and never ticks; it faces nothing in
 * particular, and the block it touches is no part of what it shows.
 */
public final class ConsolePiece implements ConduitPiece {

    private final EnergyPurse purse = new EnergyPurse();

    /** What a deposit drew and did not spend, kept for the next one. */
    public EnergyPurse purse() {
        return purse;
    }

    @Override
    public MenuProvider menu(PieceContext context) {
        return new SimpleMenuProvider(
                (containerId, inventory, player) -> new ConsoleMenu(containerId, inventory, this, context),
                Component.translatable("item." + Constants.MOD_ID + ".storage_console"));
    }

    @Override
    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        // No setting: the sort and the search are the player's, on the client.
    }

    @Override
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        // Nothing saved.
    }
}
