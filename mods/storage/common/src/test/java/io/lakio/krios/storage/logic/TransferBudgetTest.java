package io.lakio.krios.storage.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.lakio.krios.storage.StorageBalance;
import org.junit.jupiter.api.Test;

class TransferBudgetTest {

    @Test
    void theRateOfATierIsCutToTheCadence() {
        assertEquals(4, TransferBudget.itemsPerVisit(8, 10), "8 a second, a visit every half second");
        assertEquals(32, TransferBudget.itemsPerVisit(64, 10));
        assertEquals(8, TransferBudget.itemsPerVisit(8, 20));
    }

    @Test
    void aSlowRateOnAShortCadenceStillMovesOne() {
        assertEquals(1, TransferBudget.itemsPerVisit(8, 1));
    }

    @Test
    void theLastTierHasNoLimit() {
        assertEquals(TransferBudget.NO_LIMIT, TransferBudget.itemsPerVisit(TransferBudget.NO_LIMIT, 10));
    }

    @Test
    void theTiersOfTheCoreGiveTheDesignsRates() {
        assertEquals(8, StorageBalance.itemsPerSecond(1));
        assertEquals(64, StorageBalance.itemsPerSecond(2));
        assertEquals(512, StorageBalance.itemsPerSecond(3));
        assertEquals(TransferBudget.NO_LIMIT, StorageBalance.itemsPerSecond(4));
        assertEquals(8, StorageBalance.itemsPerSecond(0), "below the first tier: the first rate");
        assertEquals(TransferBudget.NO_LIMIT, StorageBalance.itemsPerSecond(9), "past the table: the last rate");
    }

    @Test
    void energyPaysForWholeItemsOnly() {
        assertEquals(3, TransferBudget.affordable(10, 7, 2), "7 E at 2 E an item");
        assertEquals(10, TransferBudget.affordable(10, 500, 2), "never more than wanted");
        assertEquals(0, TransferBudget.affordable(10, 1, 2));
    }

    @Test
    void anItemThatCostsNothingNeedsNoEnergy() {
        assertEquals(10, TransferBudget.affordable(10, 0, 0));
    }

    @Test
    void theCostOfARateWithNoLimitDoesNotOverflow() {
        assertEquals(12, TransferBudget.cost(4, 3));
        assertEquals(3L * Integer.MAX_VALUE, TransferBudget.cost(TransferBudget.NO_LIMIT, 3));
    }

    @Test
    void theEnergyToDrawIsWhatIsMissingRoundedUp() {
        assertEquals(4, TransferBudget.energyToDraw(4, 1000, 0, 1000), "4 items at 1 E");
        assertEquals(2, TransferBudget.energyToDraw(3, 500, 0, 1000), "1.5 E missing: 2 drawn");
        assertEquals(1, TransferBudget.energyToDraw(3, 500, 500, 1000), "half an E held: 1 E more");
        assertEquals(0, TransferBudget.energyToDraw(3, 500, 1500, 1000), "all held already");
        assertEquals(0, TransferBudget.energyToDraw(3, 500, 9000, 1000), "more held than needed");
        assertEquals(0, TransferBudget.energyToDraw(5, 0, 0, 1000), "an item that costs nothing");
    }

    @Test
    void theEnergyToDrawForARateWithNoLimitIsCappedNotNegative() {
        assertEquals(Integer.MAX_VALUE, TransferBudget.energyToDraw(TransferBudget.NO_LIMIT, 10_000, 0, 1000));
        assertEquals(2_147_484, TransferBudget.energyToDraw(TransferBudget.NO_LIMIT, 1, 0, 1000),
                "2 147 483 647 thousandths, rounded up to the whole E");
    }
}
