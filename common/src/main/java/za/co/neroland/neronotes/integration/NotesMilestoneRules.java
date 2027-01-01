package za.co.neroland.neronotes.integration;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.neronotes.band.CrowdRules;

/**
 * Pure rung decisions for {@link NotesMilestones}, free of game classes so they
 * can be unit tested. Every input is data NeroNotes already holds (the live
 * subscriber sets and the library table); nothing here adds a stored counter.
 */
public final class NotesMilestoneRules {

    /** Listener rungs for one channel (listeners other than its owner). */
    public static final int[] LISTENER_RUNGS = {10, 25};

    /**
     * Published rungs for one author (visible library entries). 25 is the
     * default {@code library.per_player_quota}, so the top rung is reachable
     * on a default server.
     */
    public static final int[] PUBLISHED_RUNGS = {10, 25};

    /** A song played this well, in percent, counts as flawless. */
    private static final int FLAWLESS = 95;

    /** A concert counts as a deed for whoever played at least one of its songs this well, in percent. */
    private static final int PLAYED = 50;

    private NotesMilestoneRules() {
    }

    /** Whether a count moving from {@code before} to {@code after} crossed {@code rung} upwards. */
    public static boolean crossed(int before, int after, int rung) {
        return before < rung && after >= rung;
    }

    /** The record gates one finished song opens for a player who hit something in it. */
    public static List<String> performed(int playing, int percent, boolean concert, int listeners, int most) {
        List<String> gates = new ArrayList<>();
        gates.add("first_song");
        if (playing > 1) {
            gates.add("played_together");
        }
        if (percent >= FLAWLESS) {
            gates.add("flawless");
        }
        if (concert) {
            gates.add("first_concert");
            if (CrowdRules.fullHouse(listeners, most)) {
                gates.add("full_house");
            }
        }
        return gates;
    }

    /** Whether one finished song is enough for its concert to count for this player. */
    public static boolean counts(int percent, boolean concert) {
        return concert && percent >= PLAYED;
    }

    /** Whether {@code count} has reached {@code rung}. */
    public static boolean reached(int count, int rung) {
        return count >= rung;
    }
}
