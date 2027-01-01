package za.co.neroland.neronotes.band;

/**
 * The server's own stage time. It follows the real clock, not the tick count, so music keeps its speed on a busy
 * server; a long gap is a paused game and counts as nothing.
 */
public final class StageTime {

    private static final long PAUSE_NANOS = 2_000_000_000L;

    private double position;
    private long last;

    public StageTime(double position, long nano) {
        this.position = position;
        this.last = nano;
    }

    public double advance(long nano) {
        long passed = nano - last;
        last = nano;
        if (passed > 0 && passed < PAUSE_NANOS) {
            position += passed / 1.0e6;
        }
        return position;
    }

    public double position() {
        return position;
    }
}
