package io.lakio.krios.storage.piece;

import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.storage.logic.TransferBudget;

/**
 * What a piece pays the network for the items it moves (ADR-053, ADR-057):
 * it draws whole E from the pool, counts in thousandths so a cost under one
 * E still costs, and keeps what it drew and did not spend for the next
 * move. Not saved: at most one move's cost.
 */
public final class EnergyPurse {

    /** Thousandths of E in one E. */
    static final int MILLI = 1000;

    private long heldMilli;

    /** Draws what {@code wanted} items cost and are not paid yet; returns the items now paid for. */
    public int pay(PieceContext context, int wanted, int costMilli) {
        int toDraw = TransferBudget.energyToDraw(wanted, costMilli, heldMilli, MILLI);
        if (toDraw > 0) {
            heldMilli += (long) context.drawEnergy(toDraw) * MILLI;
        }
        return TransferBudget.affordable(wanted, heldMilli, costMilli);
    }

    /** {@code items} of those paid for moved: their cost leaves the purse. */
    public void spend(int items, int costMilli) {
        heldMilli -= TransferBudget.cost(items, costMilli);
    }
}
