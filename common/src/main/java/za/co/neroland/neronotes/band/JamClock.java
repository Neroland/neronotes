package za.co.neroland.neronotes.band;

/**
 * The shared beat of a jam. Times are milliseconds from its first beat. Everybody hears the others one whole
 * bar later, moved onto the nearest sixteenth, so a slow connection never puts a note off the beat.
 *
 * @param tempo beats a minute
 */
public record JamClock(int tempo) {

    public static final int SLOWEST = 60;
    public static final int FASTEST = 180;
    public static final int STEP = 10;
    public static final int USUAL = 120;
    public static final int BEATS = 4;
    private static final int SIXTEENTHS = 16;

    public double beat() {
        return 60_000.0 / tempo;
    }

    public double sixteenth() {
        return bar() / SIXTEENTHS;
    }

    public double bar() {
        return beat() * BEATS;
    }

    /** When a note played at {@code ms} sounds for everybody else. */
    public double echo(double ms) {
        return Math.round(ms / sixteenth()) * sixteenth() + bar();
    }

    /** The running number of the sixteenth at {@code ms}; negative before the first beat. */
    public long step(double ms) {
        return (long) Math.floor(ms / sixteenth() + 1.0e-6);
    }
}
