package za.co.neroland.neronotes.instrument;

/** The names of notes and keys, as musicians write them. */
public final class Keys {

    /** The twelve roots, from C. */
    public static final int COUNT = 12;

    private static final String[] NAMES = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};

    private Keys() {
    }

    /** The name of a root or a pitch without its octave. */
    public static String name(int pitch) {
        return NAMES[Math.floorMod(pitch, COUNT)];
    }
}
