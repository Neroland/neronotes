package za.co.neroland.neronotes.instrument;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * How many notes a player may send: a bucket that fills with time. Session memory only, emptied when a player leaves.
 * Used on the server thread.
 */
public final class NoteLimiter {

    /** Notes in a row without a pause, enough for a chord and a roll. */
    public static final double BURST = 16.0;
    /** Notes a second that can go on for ever. */
    public static final double PER_SECOND = 20.0;

    private static final class Bucket {
        private double notes = BURST;
        private long lastTick;
    }

    private final Map<UUID, Bucket> buckets = new HashMap<>();

    /** Takes one note out of the player's bucket; false when it is empty. */
    public boolean take(UUID player, long gameTick) {
        Bucket bucket = buckets.computeIfAbsent(player, ignored -> {
            Bucket fresh = new Bucket();
            fresh.lastTick = gameTick;
            return fresh;
        });
        long passed = Math.max(0, gameTick - bucket.lastTick);
        bucket.lastTick = gameTick;
        bucket.notes = Math.min(BURST, bucket.notes + passed * PER_SECOND / 20.0);
        if (bucket.notes < 1.0) {
            return false;
        }
        bucket.notes -= 1.0;
        return true;
    }

    public void forget(UUID player) {
        buckets.remove(player);
    }

    public void clear() {
        buckets.clear();
    }

    /** How many players have a bucket. */
    public int size() {
        return buckets.size();
    }
}
