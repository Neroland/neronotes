package za.co.neroland.neronotes.band;

/**
 * Where a client's stage stands, in milliseconds from the first beat. The server says so now and then; in between
 * this runs by the computer's own clock. A small difference is made up so slowly that nobody hears it, a big one at once.
 */
public final class StageClock {

    private static final double JUMP_MS = 250.0;
    private static final double CATCH_UP = 0.03;

    private double position;
    private double behind;
    private long last;
    private boolean set;

    /** The server's word: the stage stood at {@code ms} at {@code nano}. */
    public void report(double ms, long nano) {
        now(nano);
        double off = ms - position;
        if (!set || Math.abs(off) > JUMP_MS) {
            position = ms;
            behind = 0;
            last = nano;
            set = true;
        } else {
            behind = off;
        }
    }

    public double now(long nano) {
        if (!set) {
            return 0;
        }
        double passed = Math.max(0, (nano - last) / 1.0e6);
        last = nano;
        double step = Math.copySign(Math.min(Math.abs(behind), passed * CATCH_UP), behind);
        behind -= step;
        position += passed + step;
        return position;
    }

    /** The game stood still: the time until {@code nano} does not count. */
    public void hold(long nano) {
        last = nano;
    }

    public void forget() {
        set = false;
    }
}
