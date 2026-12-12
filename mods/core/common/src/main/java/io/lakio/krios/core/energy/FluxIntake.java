package io.lakio.krios.core.energy;

/**
 * Turns the energy of other mods (FE, TRE) into Krios energy at the
 * server's rate (ADR-053), a whole number of thousandths of E per unit.
 * The fraction of an E a conversion leaves is carried to the next one, so
 * a rate below one loses nothing when energy comes one unit at a time.
 */
public final class FluxIntake {

    /** Thousandths of an E owed from the conversions so far, below 1000. */
    private int carryPermille;

    /**
     * The most units, up to {@code offered}, whose energy fits in
     * {@code roomE}; none at a rate of zero, which closes the inlet.
     */
    public long acceptable(long offered, int roomE, int ratePermille) {
        if (offered <= 0 || roomE <= 0 || ratePermille <= 0) {
            return 0;
        }
        // n units make (n * rate + carry) / 1000 E, rounded down: the largest n that stays within the room.
        long most = ((roomE + 1L) * 1000 - 1 - carryPermille) / ratePermille;
        return Math.min(offered, most);
    }

    /** The E made by {@code units}, which {@link #acceptable} said fit; keeps the fraction left. */
    public int convert(long units, int ratePermille) {
        long thousandths = units * ratePermille + carryPermille;
        carryPermille = (int) (thousandths % 1000);
        return (int) (thousandths / 1000);
    }
}
