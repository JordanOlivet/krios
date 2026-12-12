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
    void theCostOfARateWithNoLimitStopsWhereAnIntEnds() {
        assertEquals(12, TransferBudget.cost(4, 3));
        assertEquals(Integer.MAX_VALUE, TransferBudget.cost(TransferBudget.NO_LIMIT, 3));
    }
}
