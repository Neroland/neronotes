package za.co.neroland.neronotes.band;

/** How close to the beat a hit was. The order goes over the wire: append only. */
public enum Grade {
    PERFECT(60, 1.2F, 100),
    GOOD(130, 0.8F, 70),
    OK(Grade.WINDOW_MS, 0.3F, 40),
    MISS(Integer.MAX_VALUE, -1.5F, 0);

    /** A key pressed this many milliseconds early or late still counts. */
    public static final int WINDOW_MS = 200;

    private final int within;
    private final float applause;
    private final int points;

    Grade(int within, float applause, int points) {
        this.within = within;
        this.applause = applause;
        this.points = points;
    }

    public static Grade of(double offsetMs) {
        for (Grade grade : values()) {
            if (Math.abs(offsetMs) <= grade.within) {
                return grade;
            }
        }
        return MISS;
    }

    public static Grade byOrdinal(int ordinal) {
        Grade[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : MISS;
    }

    /** What one gem of this grade does to the applause meter. */
    public float applause() {
        return applause;
    }

    public int points() {
        return points;
    }

    public String translationKey() {
        return "neronotes.grade." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
