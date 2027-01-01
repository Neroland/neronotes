package za.co.neroland.neronotes.band;

/** The applause meter of a concert, 0 to 100. It starts in the middle and follows how the band plays. */
public final class Applause {

    private static final float START = 50F;

    private float value = START;

    /** One gem of one part. With more players each counts a little less, so a big band moves it no faster. */
    public void add(Grade grade, int players) {
        value = Math.min(100F, Math.max(0F, value + grade.applause() / (float) Math.sqrt(Math.max(1, players))));
    }

    public int percent() {
        return Math.round(value);
    }

    /** How many listeners a crowd of at most {@code most} has at this applause: never nobody, for nobody is punished. */
    public int crowd(int most) {
        return most <= 0 ? 0 : Math.max(1, Math.round(most * (0.25F + 0.75F * value / 100F)));
    }
}
