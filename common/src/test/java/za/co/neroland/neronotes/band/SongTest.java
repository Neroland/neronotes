package za.co.neroland.neronotes.band;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neronotes.score.Score;

class SongTest {

    private static Score score(int tempo, int loopEnd, int... tickPitch) {
        List<Score.Note> notes = new ArrayList<>();
        for (int i = 0; i < tickPitch.length; i += 2) {
            notes.add(new Score.Note(tickPitch[i], tickPitch[i + 1], 100, 1));
        }
        return new Score(1, tempo, 4, 0, loopEnd, List.of(new Score.Layer("neronotes:crystal_pluck", notes)));
    }

    @Test
    void timesFollowTempoAndSpeed() {
        Score score = score(150, 0, 0, 60, 4, 62);
        assertEquals(400, Song.of(score, 100).parts().get(0).ms(1), 1e-9);
        assertEquals(800, Song.of(score, 50).parts().get(0).ms(1), 1e-9);
        assertEquals(500, Song.of(score, 100).lengthMs(), 1e-9);
    }

    @Test
    void aLoopIsPlayedOnceUpToItsEnd() {
        Song song = Song.of(score(150, 8, 0, 60, 4, 62, 8, 64), 100);
        assertEquals(2, song.parts().get(0).notes());
        assertEquals(800, song.lengthMs(), 1e-9);
    }

    @Test
    void fastRunsAndChordsAreOneGem() {
        Song.Part part = Song.of(score(150, 0, 0, 60, 0, 67, 1, 72, 2, 64), 100).parts().get(0);
        assertEquals(2, part.gems().size());
        assertEquals(3, part.gems().get(0).to());
        assertEquals(67, part.lanePitch(part.gems().get(0).lane()));
        assertEquals(64, part.lanePitch(part.gems().get(1).lane()));
    }

    @Test
    void drumsKeepTheirOwnPads() {
        Score.Layer layer = new Score.Layer("neronotes:plasma_kick",
                java.util.List.of(new Score.Note(0, 36, 100, 1), new Score.Note(8, 48, 100, 1), new Score.Note(16, 52, 100, 1)));
        Song.Part part = Song.of(new Score(1, 150, 4, 0, 0, java.util.List.of(layer)), 100).parts().get(0);
        assertEquals(0, part.gems().get(0).lane());
        assertEquals(1, part.gems().get(1).lane());
        assertEquals(2, part.gems().get(2).lane());
        assertEquals(47, part.lanePitch(1));
    }

    @Test
    void lanesRiseWithThePitchAndStayInside() {
        int[] notes = new int[40];
        for (int i = 0; i < 20; i++) {
            notes[i * 2] = i * 4;
            notes[i * 2 + 1] = 40 + i;
        }
        Song.Part part = Song.of(score(150, 0, notes), 100).parts().get(0);
        int last = 0;
        for (Song.Gem gem : part.gems()) {
            assertTrue(gem.lane() >= last && gem.lane() < Song.LANES);
            last = gem.lane();
        }
        assertEquals(0, part.gems().get(0).lane());
        assertEquals(Song.LANES - 1, last);
    }

    @Test
    void aSilentPartHasNothingToHit() {
        assertTrue(Song.of(score(120, 0), 100).parts().get(0).gems().isEmpty());
        assertEquals(0, Song.of(score(120, 0), 100).lengthMs());
    }

    @Test
    void gradesAndTally() {
        assertEquals(Grade.PERFECT, Grade.of(-60));
        assertEquals(Grade.GOOD, Grade.of(100));
        assertEquals(Grade.OK, Grade.of(-200));
        assertEquals(Grade.MISS, Grade.of(201));
        Tally tally = new Tally();
        tally.add(Grade.PERFECT);
        tally.add(Grade.PERFECT);
        tally.add(Grade.MISS);
        assertEquals(67, tally.percent());
        assertEquals(2, tally.best());
        assertEquals(0, tally.streak());
    }

    @Test
    void applauseStaysInsideAndKeepsSomebody() {
        Applause applause = new Applause();
        for (int i = 0; i < 200; i++) {
            applause.add(Grade.MISS, 1);
        }
        assertEquals(0, applause.percent());
        assertEquals(6, applause.crowd(24));
        assertEquals(0, applause.crowd(0));
        for (int i = 0; i < 200; i++) {
            applause.add(Grade.PERFECT, 4);
        }
        assertEquals(24, applause.crowd(24));
    }
}
