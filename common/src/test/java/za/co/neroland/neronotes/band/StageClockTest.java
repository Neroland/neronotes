package za.co.neroland.neronotes.band;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StageClockTest {

    private static final long MS = 1_000_000L;

    @Test
    void anEchoIsOneBarLaterOnTheGrid() {
        JamClock jam = new JamClock(150);
        assertEquals(1600, jam.bar(), 1e-9);
        assertEquals(1600 + 400, jam.echo(430), 1e-9);
        assertEquals(1600 + 500, jam.echo(460), 1e-9);
        assertEquals(-1, jam.step(-1));
        assertEquals(4, jam.step(400));
    }

    @Test
    void theClockRunsByItselfAndMakesUpSlowly() {
        StageClock clock = new StageClock();
        clock.report(-1000, 0);
        assertEquals(0, clock.now(1000 * MS), 1e-6);
        clock.report(30, 1000 * MS);
        assertEquals(0, clock.now(1000 * MS), 1e-6);
        assertEquals(103, clock.now(1100 * MS), 1e-6);
        assertEquals(3030, clock.now(4000 * MS), 1e-6);
    }

    @Test
    void aBigDifferenceIsMadeUpAtOnceAndItNeverRunsBackwards() {
        StageClock clock = new StageClock();
        clock.report(0, 0);
        clock.report(900, 100 * MS);
        assertEquals(900, clock.now(100 * MS), 1e-6);
        clock.report(700, 100 * MS);
        double before = clock.now(100 * MS);
        for (int i = 101; i < 200; i++) {
            double now = clock.now(i * MS);
            assertTrue(now > before);
            before = now;
        }
    }

    @Test
    void aPausedGameStandsStill() {
        StageTime time = new StageTime(0, 0);
        assertEquals(50, time.advance(50 * MS), 1e-6);
        assertEquals(50, time.advance(60_000 * MS), 1e-6);
        assertEquals(100, time.advance(60_050 * MS), 1e-6);
    }
}
