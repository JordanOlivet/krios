package io.lakio.krios.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FluxIntakeTest {

    @Test
    void oneForOneTakesWhatFitsTheRoom() {
        FluxIntake intake = new FluxIntake();
        assertEquals(40, intake.acceptable(40, 100, 1000));
        assertEquals(100, intake.acceptable(250, 100, 1000));
        assertEquals(100, intake.convert(100, 1000));
    }

    @Test
    void nothingFitsWithNoRoomNoOfferOrAClosedRate() {
        FluxIntake intake = new FluxIntake();
        assertEquals(0, intake.acceptable(50, 0, 1000));
        assertEquals(0, intake.acceptable(0, 100, 1000));
        assertEquals(0, intake.acceptable(-5, 100, 1000));
        assertEquals(0, intake.acceptable(50, 100, 0), "a rate of zero closes the inlet");
    }

    @Test
    void aRateBelowOneLosesNothingOneUnitAtATime() {
        FluxIntake intake = new FluxIntake();
        int made = 0;
        for (int i = 0; i < 10; i++) {
            assertEquals(1, intake.acceptable(1, 100, 250));
            made += intake.convert(1, 250);
        }
        assertEquals(2, made, "10 units at a quarter make 2 E, and half an E is owed");
        made += intake.convert(2, 250);
        assertEquals(3, made, "the half owed and two more quarters make the third");
    }

    @Test
    void aRateAboveOneNeverOverfillsTheRoom() {
        FluxIntake intake = new FluxIntake();
        // 2.5 E per unit, 10 E of room: 4 units make exactly 10.
        assertEquals(4, intake.acceptable(100, 10, 2500));
        assertEquals(10, intake.convert(4, 2500));
        // 7 E of room: 3 units would make 7.5, which rounds down to 7 and owes a half.
        assertEquals(3, intake.acceptable(100, 7, 2500));
        assertEquals(7, intake.convert(3, 2500));
        // With the half owed, 3 more units would make 8: only 2 fit in 7 (5.5, rounded down to 5).
        assertEquals(2, intake.acceptable(100, 7, 2500));
        assertEquals(5, intake.convert(2, 2500));
    }

    @Test
    void aLargeOfferDoesNotOverflow() {
        FluxIntake intake = new FluxIntake();
        assertEquals(Integer.MAX_VALUE, intake.acceptable(Long.MAX_VALUE, Integer.MAX_VALUE, 1000));
        assertEquals(Integer.MAX_VALUE, intake.convert(Integer.MAX_VALUE, 1000));
    }
}
