package za.co.neroland.neronotes.band;

/** Where a stage is. {@link #PLAYING} starts with the count-in, {@link #BREAK} is the pause between two songs. Sent: append only. */
public enum StagePhase {
    IDLE,
    PLAYING,
    BREAK;

    public static StagePhase byOrdinal(int ordinal) {
        return ordinal > 0 && ordinal < values().length ? values()[ordinal] : IDLE;
    }
}
