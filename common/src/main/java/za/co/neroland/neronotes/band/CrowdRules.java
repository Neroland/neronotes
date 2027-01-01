package za.co.neroland.neronotes.band;

/** The numbers behind a concert's crowd and its tips. Plain sums, so they can be tested without a world. */
public final class CrowdRules {

    /** Nerans come only in their free time, from the end of work until they go to bed. */
    private static final int EVENING_FROM = 11_000;
    private static final int EVENING_TO = 12_500;
    private static final int DAY = 24_000;

    private static final double FRONT_ROW = 5;
    private static final double LAST_FRONT_ROW = 14;
    /** The room the crowd leaves the band. */
    private static final double ROOM = 3;
    private static final double ROW_DEPTH = 1.3;
    private static final int ROW = 8;
    /** Nobody bobs faster than twice a second. */
    private static final double FASTEST_BOB_MS = 500;

    public static final int CHEER = 70;
    private static final int CLAP = 20;
    /** So many listeners are a full house, or the whole crowd where the server allows fewer. */
    private static final int FULL_HOUSE = 12;

    private CrowdRules() {
    }

    public static boolean evening(long time) {
        long day = Math.floorMod(time, (long) DAY);
        return day >= EVENING_FROM && day < EVENING_TO;
    }

    /** How far from the desk the first row stands, for a band that stands up to {@code band} blocks away from it. */
    public static double front(double band) {
        return Math.max(FRONT_ROW, Math.min(LAST_FRONT_ROW, band + ROOM));
    }

    /** How far from the desk the listener with this number stands. */
    public static double distance(double front, int listener) {
        return front + ROW_DEPTH * (listener / ROW);
    }

    /** The running number of the bob at {@code ms}: on the beat, on every second one of a fast song. */
    public static long bob(double ms, double beatMs) {
        double step = beatMs;
        while (step < FASTEST_BOB_MS) {
            step *= 2;
        }
        return (long) Math.floor(ms / step);
    }

    public static boolean cheers(int applause) {
        return applause >= CHEER;
    }

    public static boolean claps(int applause) {
        return applause >= CLAP;
    }

    public static boolean fullHouse(int listeners, int most) {
        return listeners > 0 && listeners >= Math.min(FULL_HOUSE, most);
    }

    /** A tip shared out evenly; the first ones get what does not divide. */
    public static int[] share(int amount, int players) {
        int[] shares = new int[Math.max(0, players)];
        for (int i = 0; i < shares.length; i++) {
            shares[i] = amount / players + (i < amount % players ? 1 : 0);
        }
        return shares;
    }
}
