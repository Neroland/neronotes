package za.co.neroland.neronotes.band;

/** How one player did in one song. Lives in memory until the next song starts. */
public final class Tally {

    private int hits;
    private int misses;
    private int points;
    private int streak;
    private int best;

    public void add(Grade grade) {
        points += grade.points();
        if (grade == Grade.MISS) {
            misses++;
            streak = 0;
        } else {
            hits++;
            best = Math.max(best, ++streak);
        }
    }

    public int hits() {
        return hits;
    }

    public int gems() {
        return hits + misses;
    }

    public int streak() {
        return streak;
    }

    public int best() {
        return best;
    }

    /** From 0 to 100: a perfect hit on every gem is 100. */
    public int percent() {
        return gems() == 0 ? 0 : Math.round(points / (float) gems());
    }
}
