package za.co.neroland.neronotes.band;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import za.co.neroland.neronotes.integration.NotesMilestoneRules;

class CrowdTest {

    @Test
    void aGoodShowFillsTheGroundAndABadOneIsNeverEmpty() {
        Applause applause = new Applause();
        int start = applause.crowd(24);
        for (int i = 0; i < 200; i++) {
            applause.add(Grade.PERFECT, 1);
        }
        assertEquals(24, applause.crowd(24));
        assertTrue(CrowdRules.cheers(applause.percent()));
        for (int i = 0; i < 400; i++) {
            applause.add(Grade.MISS, 1);
        }
        assertTrue(applause.crowd(24) < start);
        assertTrue(applause.crowd(24) >= 1);
        assertEquals(0, applause.crowd(0));
        assertFalse(CrowdRules.claps(applause.percent()));
    }

    @Test
    void nobodyBobsFasterThanTwiceASecond() {
        for (double beat : new double[] {62.5, 250, 333, 500, 1000}) {
            long bobs = CrowdRules.bob(60_000, beat);
            assertTrue(bobs <= 120 && bobs >= 60, beat + " ms: " + bobs);
        }
    }

    @Test
    void nobodyLosesATipToTheSums() {
        assertArrayEquals(new int[] {4, 3, 3}, CrowdRules.share(10, 3));
        assertArrayEquals(new int[] {1, 0, 0, 0}, CrowdRules.share(1, 4));
        assertEquals(0, CrowdRules.share(10, 0).length);
    }

    @Test
    void nobodyLeavesWorkOrBed() {
        assertFalse(CrowdRules.evening(6_000));
        assertTrue(CrowdRules.evening(11_500));
        assertTrue(CrowdRules.evening(24_000L * 7 + 12_000));
        assertFalse(CrowdRules.evening(13_000));
    }

    @Test
    void rowsGoBack() {
        assertEquals(CrowdRules.distance(5, 0), CrowdRules.distance(5, 7));
        assertTrue(CrowdRules.distance(5, 8) > CrowdRules.distance(5, 7));
    }

    @Test
    void oneSongOpensWhatItEarned() {
        assertEquals(List.of("first_song"), NotesMilestoneRules.performed(1, 40, false, 20, 24));
        assertEquals(List.of("first_song", "played_together", "flawless", "first_concert", "full_house"),
                NotesMilestoneRules.performed(2, 97, true, 12, 24));
        assertEquals(List.of("first_song", "first_concert"), NotesMilestoneRules.performed(1, 60, true, 0, 0));
    }
}
