package za.co.neroland.neronotes.band;

import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neronotes.config.NeroNotesConfig;
import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.instrument.NoteLimiter;
import za.co.neroland.neronotes.item.InstrumentItem;
import za.co.neroland.neronotes.network.PerformerNotePayload;
import za.co.neroland.neronotes.network.PlayNotePayload;
import za.co.neroland.neronotes.platform.Services;

/**
 * Playing away from a stage: a note is heard at once by whoever plays it and, as fast as the network brings it, by
 * everybody near, like a tapped Resonant Block. Nothing about it is stored.
 */
public final class NotePlay {

    /** How loud an instrument is played, of 127. */
    public static final int VELOCITY = 110;

    /** One limiter for every way a player can send notes. */
    static final NoteLimiter LIMITER = new NoteLimiter();

    private NotePlay() {
    }

    /** A player struck a note key. The hand, the instrument's range and the rate are checked here. */
    public static void onNote(PlayNotePayload payload, ServerPlayer player) {
        Instrument instrument = mayPlay(player);
        if (instrument == null || !instrument.reaches(payload.pitch())) {
            return;
        }
        send(player, instrument, payload.pitch(), 0);
    }

    /** The instrument in this player's hand if they may sound a note now, else null. Takes one note from their allowance. */
    static Instrument mayPlay(ServerPlayer player) {
        Instrument instrument = InstrumentItem.heldBy(player);
        if (instrument == null || player.isSpectator() || !player.isAlive()
                || !LIMITER.take(player.getUUID(), player.level().getGameTime())) {
            return null;
        }
        return instrument;
    }

    /** Lets everybody in range but the player hear a note and see it played. */
    static void send(ServerPlayer player, Instrument instrument, int pitch, int delayTicks) {
        PerformerNotePayload note = new PerformerNotePayload(player.getId(), instrument.ordinal(), pitch, VELOCITY, delayTicks);
        double range = NeroNotesConfig.EMIT_RANGE_BLOCKS.get();
        ServerLevel level = (ServerLevel) player.level();
        for (ServerPlayer listener : level.players()) {
            if (listener != player && listener.distanceToSqr(player) <= range * range) {
                Services.network().sendToPlayer(listener, note);
            }
        }
    }

    public static void forget(UUID player) {
        LIMITER.forget(player);
    }

    public static void clear() {
        LIMITER.clear();
    }
}
