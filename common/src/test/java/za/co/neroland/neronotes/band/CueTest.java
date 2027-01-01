package za.co.neroland.neronotes.band;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class CueTest {

    private static int count(Cue cue, int bar, double until) {
        int count = 0;
        for (double ms = -2000; ms < until; ms += 50) {
            count += cue.between(ms - 50, ms, 500, bar) ? 1 : 0;
        }
        return count;
    }

    @Test
    void everyCueFallsOnceForEachBeatOrBar() {
        assertEquals(8, count(Cue.BEAT, 1, 4000));
        assertEquals(2, count(Cue.BAR, 1, 4000));
        assertEquals(1, count(Cue.ONE_BAR, 1, 4000));
        assertEquals(1, count(Cue.ONE_BAR, 2, 4000));
        assertEquals(0, count(Cue.ONE_BAR, 3, 4000));
        assertEquals(0, count(Cue.END, 1, 4000));
    }

    @Test
    void theCountInIsSilent() {
        assertEquals(0, count(Cue.BEAT, 1, 0));
        assertFalse(Cue.BEAT.between(0, 500, 0, 1));
    }

    @Test
    void aBoxThatWakesInTheMiddleOfASongGivesNoOldCue() {
        assertFalse(Cue.ONE_BAR.between(Double.NEGATIVE_INFINITY, 9000, 500, 20));
    }
}
