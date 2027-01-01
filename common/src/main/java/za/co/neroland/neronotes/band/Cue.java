package za.co.neroland.neronotes.band;

/** What a Cue Box waits for. Saved by number: append only. */
public enum Cue {
    BEAT,
    BAR,
    ONE_BAR,
    END;

    public static final int LAST_BAR = 999;
    private static final Cue[] ALL = values();

    public static Cue byOrdinal(int ordinal) {
        return ALL[Math.floorMod(ordinal, ALL.length)];
    }

    /** Whether the cue falls after one moment of a song and not after another, both in milliseconds. */
    public boolean between(double from, double to, double beatMs, int bar) {
        if (this == END || beatMs <= 0 || to < 0 || to <= from) {
            return false;
        }
        double start = Math.max(from, -1);
        double barMs = beatMs * JamClock.BEATS;
        return switch (this) {
            case BEAT -> Math.floor(to / beatMs) > Math.floor(start / beatMs);
            case BAR -> Math.floor(to / barMs) > Math.floor(start / barMs);
            case ONE_BAR -> start < (bar - 1) * barMs && to >= (bar - 1) * barMs;
            case END -> false;
        };
    }
}
