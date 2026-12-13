package io.lakio.krios.storage.piece;

import io.lakio.krios.core.cable.piece.ConduitPieces;
import io.lakio.krios.core.cable.piece.PieceType;
import io.lakio.krios.storage.Constants;
import io.lakio.krios.storage.registry.ModItems;

/** This mod's kinds of piece, declared to core (ADR-055). Their ids are saved with each piece: final. */
public final class StoragePieces {

    public static final PieceType QUANTUM_TRANSCEIVER = ConduitPieces.register(new PieceType(
            Constants.id("quantum_transceiver"), ModItems.QUANTUM_TRANSCEIVER, TransceiverPiece::new));

    public static final PieceType STORAGE_INDEXER = ConduitPieces.register(new PieceType(
            Constants.id("storage_indexer"), ModItems.STORAGE_INDEXER, IndexerPiece::new));

    public static final PieceType STORAGE_CONSOLE = ConduitPieces.register(new PieceType(
            Constants.id("storage_console"), ModItems.STORAGE_CONSOLE, ConsolePiece::new));

    private StoragePieces() {
    }

    public static void init() {
        // Forces the declarations; called once from CommonClass.init().
    }
}
