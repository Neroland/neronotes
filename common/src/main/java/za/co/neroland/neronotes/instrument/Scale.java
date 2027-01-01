package za.co.neroland.neronotes.instrument;

/**
 * The eight notes the note keys play, as half steps above the root. A song or a jam in a major key offers the major
 * scales, one in a minor key the minor ones, so a band in one key never clashes by accident.
 */
public enum Scale {
    MAJOR("major", false, 0, 2, 4, 5, 7, 9, 11, 12),
    MAJOR_PENTATONIC("major_pentatonic", false, 0, 2, 4, 7, 9, 12, 14, 16),
    MINOR("minor", true, 0, 2, 3, 5, 7, 8, 10, 12),
    MINOR_PENTATONIC("minor_pentatonic", true, 0, 3, 5, 7, 10, 12, 15, 17),
    BLUES("blues", true, 0, 3, 5, 6, 7, 10, 12, 15);

    /** How many notes a scale offers: one for each note key. */
    public static final int NOTES = 8;

    private final String id;
    private final boolean minor;
    private final int[] steps;

    Scale(String id, boolean minor, int... steps) {
        if (steps.length != NOTES) {
            throw new IllegalArgumentException("A scale has " + NOTES + " notes");
        }
        this.id = id;
        this.minor = minor;
        this.steps = steps;
    }

    public String id() {
        return id;
    }

    public boolean minor() {
        return minor;
    }

    public String translationKey() {
        return "neronotes.scale." + id;
    }

    /** Half steps from the root to the note of this key (0 to 7). */
    public int step(int pad) {
        return steps[Math.floorMod(pad, NOTES)];
    }

    /** The next scale a player alone gets: all five in turn. */
    public Scale next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** The next scale that fits a major or a minor key. */
    public Scale next(boolean minorKey) {
        Scale scale = next();
        while (scale.minor != minorKey) {
            scale = scale.next();
        }
        return scale;
    }

    /** This scale if it fits the key, else the first that does. */
    public Scale fitting(boolean minorKey) {
        return minor == minorKey ? this : next(minorKey);
    }
}
