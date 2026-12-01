package io.lakio.krios.industry.machine.rig;

/**
 * The zone map's edit over the vanilla menu button channel, no custom packet
 * (ADR-040: checked at build). The button click packet carries the id as a
 * VarInt, a whole int, so one click carries one field of the drawn zone and
 * its value; a last click applies the fields received. Plain value logic:
 * the menu decodes, the screen encodes, the unit tests check both.
 */
public final class ZoneEditButtons {

    public static final int FIELD_LEFT = 0;
    public static final int FIELD_RIGHT = 1;
    public static final int FIELD_DEPTH = 2;
    public static final int FIELD_BOTTOM = 3;
    public static final int FIELD_TOP = 4;
    public static final int FIELD_COUNT = 5;

    /** First field id, clear of every machine and face button. */
    static final int BASE = 1 << 16;
    /** Ids per field: values from -OFFSET to SPAN - OFFSET - 1 (heights fit, from -4096 to 4095). */
    static final int SPAN = 1 << 13;
    static final int OFFSET = 1 << 12;

    private ZoneEditButtons() {
    }

    /** The button id carrying one field's value; the value is clamped to what an id can carry. */
    public static int encode(int field, int value) {
        if (field < 0 || field >= FIELD_COUNT) {
            throw new IllegalArgumentException("not a zone field: " + field);
        }
        int carried = Math.max(-OFFSET, Math.min(SPAN - OFFSET - 1, value));
        return BASE + field * SPAN + carried + OFFSET;
    }

    public static boolean isField(int id) {
        return id >= BASE && id < BASE + FIELD_COUNT * SPAN;
    }

    public static int field(int id) {
        return (id - BASE) / SPAN;
    }

    public static int value(int id) {
        return (id - BASE) % SPAN - OFFSET;
    }

    /** The fields of {@code extents}, in field order. */
    public static int[] fields(MiningZone.Extents extents) {
        return new int[] {extents.left(), extents.right(), extents.depth(), extents.bottom(), extents.top()};
    }

    public static MiningZone.Extents extents(int[] fields) {
        return new MiningZone.Extents(fields[FIELD_LEFT], fields[FIELD_RIGHT], fields[FIELD_DEPTH],
                fields[FIELD_BOTTOM], fields[FIELD_TOP]);
    }
}
