package za.co.neroland.neronotes.client.play;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.neronotes.band.CrowdRules;
import za.co.neroland.neronotes.band.Grade;
import za.co.neroland.neronotes.band.JamClock;
import za.co.neroland.neronotes.band.NotePlay;
import za.co.neroland.neronotes.band.Song;
import za.co.neroland.neronotes.band.Stage;
import za.co.neroland.neronotes.band.StageClock;
import za.co.neroland.neronotes.band.StageMode;
import za.co.neroland.neronotes.band.StagePhase;
import za.co.neroland.neronotes.band.Tally;
import za.co.neroland.neronotes.client.ClientPlaybackEngine;
import za.co.neroland.neronotes.config.NeroNotesConfig;
import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.network.JamEchoPayload;
import za.co.neroland.neronotes.network.JamNotePayload;
import za.co.neroland.neronotes.network.PlayHitPayload;
import za.co.neroland.neronotes.network.StageHitPayload;
import za.co.neroland.neronotes.network.StageStatePayload;
import za.co.neroland.neronotes.platform.Services;
import za.co.neroland.neronotes.score.Score;

/**
 * One stage as this client hears it.
 *
 * <p>Nobody can play together over a network in real time, so nobody tries to. In a song everybody in the band hears their
 * own notes at once and the others exactly as written, on the same clock. Listeners hear what was really played, half a
 * second behind, when every hit has arrived. In a jam everybody hears the others one bar later, in time.</p>
 */
public final class StageView {

    /** A note this late is left out: a stutter is better than a pile of notes at once. */
    private static final double TOO_LATE_MS = 250;
    /** How long after a gem a bandmate's hit may take before their light turns red. */
    private static final double SEEN_MS = 700;
    static final double AHEAD_MS = 1500;
    private static final double FASTEST_FLASH_MS = 333.3;

    private static final int KICK = 36;
    private static final int SNARE = 45;
    private static final int HAT = 54;
    private static final float QUIET = 0.35F;

    private record Due(double ms, int entityId, @Nullable Instrument instrument, String voice, int pitch, int velocity,
            float gain) {
    }

    /** How a bandmate does: the grade of their last gem. */
    record Light(Grade grade) {
    }

    final BlockPos pos;
    private StageStatePayload state;
    private final StageClock clock = new StageClock();

    private @Nullable Score score;
    private int scoreSong;
    private @Nullable Song song;
    private int laidSong;

    private double heard = Double.NEGATIVE_INFINITY;
    /** When the beat (0) and each part last sounded, by the nano clock: what the Beat Lights follow. */
    private final long[] flashes = new long[Song.PARTS + 1];
    private int[] next = new int[0];
    private int[] seen = new int[0];
    private final List<Due> due = new ArrayList<>();
    private final List<BitSet> sounded = new ArrayList<>();
    private final Map<Integer, BitSet> hits = new HashMap<>();
    private final Map<Integer, Light> lights = new HashMap<>();

    private final BitSet judged = new BitSet();
    private int cursor;
    private Tally tally = new Tally();
    private @Nullable Grade shown;
    private long shownAt;
    private @Nullable Tally result;
    private long resultAt;

    StageView(StageStatePayload state) {
        this.pos = state.stage();
        this.state = state;
        update(state, null);
    }

    // ------------------------------------------------------------------ what the server says

    void update(StageStatePayload now) {
        update(now, state);
    }

    private void update(StageStatePayload now, @Nullable StageStatePayload before) {
        state = now;
        boolean fresh = before == null || before.song() != now.song() || before.phase() != now.phase();
        if (fresh) {
            if (before != null && phase(before) == StagePhase.PLAYING && tally.gems() > 0) {
                result = tally;
                resultAt = System.nanoTime();
            }
            if (before != null && phase(before) == StagePhase.PLAYING && phase(now) == StagePhase.BREAK) {
                applaud(now);
            }
            clock.forget();
            heard = Double.NEGATIVE_INFINITY;
            due.clear();
            hits.clear();
            lights.clear();
            tally = new Tally();
            judged.clear();
            shown = null;
            song = null;
        }
        if (!playing()) {
            return;
        }
        clock.report(now.ms(), System.nanoTime());
        if (now.mode() == StageMode.SONG.ordinal() && song == null) {
            lay();
        }
        if (fresh || before.part() != now.part()) {
            judged.clear();
            cursor = 0;
            Song.Part part = part();
            double at = clock.now(System.nanoTime());
            while (part != null && cursor < part.gems().size() && part.gems().get(cursor).ms() < at) {
                cursor++;
            }
        }
    }

    /** The crowd claps after a song, and cheers after a good one. */
    private void applaud(StageStatePayload now) {
        float volume = NeroNotesConfig.VOLUME_CROWD.get().floatValue() * Math.min(1F, 0.4F + now.listeners() / 20F);
        if (now.listeners() == 0 || volume <= 0 || !CrowdRules.claps(now.applause())
                || !now.is(StageStatePayload.MEMBER | StageStatePayload.OWN) && ClientPlaybackEngine.mutesOthers()) {
            return;
        }
        ClientPlaybackEngine.playSound(CrowdRules.cheers(now.applause()) ? StageClient.CHEER : StageClient.CLAP, volume, 1F,
                pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0);
    }

    boolean idle() {
        return phase(state) == StagePhase.IDLE;
    }

    void score(int ofSong, Score laid) {
        score = laid;
        scoreSong = ofSong;
        if (playing() && song == null) {
            lay();
        }
    }

    private void lay() {
        if (score == null || scoreSong != state.song()) {
            return;
        }
        song = Song.of(score, state.speed());
        laidSong = scoreSong;
        int parts = song.parts().size();
        next = new int[parts];
        seen = new int[parts];
        sounded.clear();
        for (int i = 0; i < parts; i++) {
            sounded.add(new BitSet());
        }
    }

    void hit(StageHitPayload hit) {
        if (song == null || hit.song() != laidSong || hit.part() >= song.playable()) {
            return;
        }
        Song.Part part = song.parts().get(hit.part());
        if (hit.gem() < 0 || hit.gem() >= part.gems().size()) {
            return;
        }
        hits.computeIfAbsent(hit.entityId(), id -> new BitSet()).set(hit.gem());
        lights.put(hit.entityId(), new Light(Grade.of(hit.offset())));
        if (!member() && !sounded.get(hit.part()).get(hit.gem())) {
            sounded.get(hit.part()).set(hit.gem());
            play(part, part.gems().get(hit.gem()), hit.offset(), hit.entityId(), instrument(hit.entityId()));
        }
    }

    void echo(JamEchoPayload echo) {
        Instrument instrument = Instrument.byOrdinal(echo.instrument());
        if (instrument != null && playing()) {
            due.add(new Due(echo.ms(), echo.entityId(), instrument, instrument.voiceId(), echo.pitch(),
                    NotePlay.VELOCITY, 1.0F));
        }
    }

    /** Lines up the notes of one gem, moved by how early or late it was hit. */
    private void play(Song.Part part, Song.Gem gem, double offset, int entityId, @Nullable Instrument instrument) {
        for (int i = gem.from(); i < gem.to(); i++) {
            due.add(new Due(part.ms(i) + offset, entityId, instrument, part.voiceId(), part.pitch(i), part.velocity(i), 1.0F));
        }
    }

    // ------------------------------------------------------------------ the local player

    /** A note key while this player is in the band. Answers whether the stage took it. */
    boolean strike(Instrument instrument, int pad, int freePitch) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!member() || !playing() || minecraft.player == null) {
            return false;
        }
        double now = clock.now(System.nanoTime());
        if (jam()) {
            PerformerNotes.own(minecraft.player, instrument, freePitch);
            played(minecraft.player.getId());
            if (now >= 0) {
                Services.network().sendToServer(new JamNotePayload(pos, freePitch, now));
            }
            return true;
        }
        Song.Part part = part();
        if (part == null) {
            return false;
        }
        Song.Gem best = null;
        for (int i = cursor; i < part.gems().size(); i++) {
            Song.Gem gem = part.gems().get(i);
            if (gem.ms() > now + Grade.WINDOW_MS) {
                break;
            }
            if (gem.lane() == pad && !judged.get(i) && Math.abs(gem.ms() - now) <= Grade.WINDOW_MS
                    && (best == null || Math.abs(gem.ms() - now) < Math.abs(best.ms() - now))) {
                best = gem;
            }
        }
        if (best == null) {
            ClientPlaybackEngine.playVoice(instrument.voiceId(), instrument.fold(part.lanePitch(pad)), NotePlay.VELOCITY,
                    QUIET, minecraft.player.getX(), minecraft.player.getEyeY(), minecraft.player.getZ(), 0);
            return true;
        }
        int offset = (int) Math.round(now - best.ms());
        judged.set(best.index());
        judge(Grade.of(offset));
        played(minecraft.player.getId());
        play(part, best, offset, minecraft.player.getId(), instrument);
        pump();
        Services.network().sendToServer(new PlayHitPayload(pos, laidSong, best.index(), offset));
        return true;
    }

    long flash(int follow) {
        return flashes[follow];
    }

    private void played(int entityId) {
        List<StageStatePayload.Performer> band = state.band();
        for (int i = 0; i < band.size(); i++) {
            if (band.get(i).entityId() == entityId) {
                int part = jam() ? i : band.get(i).part();
                if (part >= 0 && part < Song.PARTS) {
                    flashes[part + 1] = System.nanoTime();
                }
            }
        }
    }

    private void judge(Grade grade) {
        tally.add(grade);
        shown = grade;
        shownAt = System.nanoTime();
    }

    // ------------------------------------------------------------------ sound

    /** Plays everything that is due. Called every frame and every tick, so that a note is at most a frame late. */
    void pump() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!playing() || minecraft.level == null) {
            return;
        }
        long nano = System.nanoTime();
        if (minecraft.isPaused()) {
            clock.hold(nano);
            return;
        }
        double now = clock.now(nano);
        double at = member() ? now : now - Stage.LISTENER_DELAY_MS;
        boolean silent = !member() && !state.is(StageStatePayload.OWN) && ClientPlaybackEngine.mutesOthers();
        double from = Math.max(heard, at - TOO_LATE_MS);
        heard = Math.max(heard, at);
        beats(minecraft.level, from, at, silent);
        if (song != null) {
            written(minecraft.level, at, silent);
            watch(now);
        }
        // Sorted, because the follow-up notes of a gem may share a frame.
        due.sort(java.util.Comparator.comparingDouble(Due::ms));
        while (!due.isEmpty() && due.get(0).ms() <= at) {
            Due note = due.remove(0);
            played(note.entityId());
            if (!silent && at - note.ms() <= TOO_LATE_MS) {
                sound(minecraft.level, note);
            }
        }
    }

    /** The count-in, and the beat of a jam. */
    private void beats(ClientLevel level, double from, double to, boolean silent) {
        double half = beatMs() / 2;
        for (long step = (long) Math.floor(from / half) + 1; step * half <= to; step++) {
            boolean onBeat = Math.floorMod(step, 2) == 0;
            // A beat faster than three a second lights the lamps on every second one, or fourth, and so on.
            if (onBeat && Math.floorMod(step / 2, (int) Math.ceil(FASTEST_FLASH_MS / beatMs())) == 0) {
                flashes[0] = System.nanoTime();
            }
            if (step < 0) {
                if (onBeat && member()) {
                    ClientPlaybackEngine.playSound(StageClient.COUNT, 0.7F, step % (2 * JamClock.BEATS) == 0 ? 1.2F : 1.0F,
                            pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0);
                }
            } else if (jam() && !silent && state.band().stream().noneMatch(one -> drums(one.instrument()))) {
                long beat = Math.floorMod(step / 2, JamClock.BEATS);
                int pitch = !onBeat ? HAT : beat % 2 == 0 ? KICK : SNARE;
                sound(level, new Due(0, -1, null, Instrument.PLASMA_DRUMS.voiceId(), pitch, onBeat ? 90 : 55, 0.8F));
            }
        }
    }

    private static boolean drums(int ordinal) {
        Instrument instrument = Instrument.byOrdinal(ordinal);
        return instrument != null && instrument.drums();
    }

    /** The parts this player hears from the score: all but their own, or for a listener all that nobody plays. */
    private void written(ClientLevel level, double at, boolean silent) {
        for (int p = 0; p < next.length; p++) {
            Song.Part part = song.parts().get(p);
            StageStatePayload.Performer performer = p < song.playable() ? performer(p) : null;
            boolean mute = silent || (member() ? p == state.part() : performer != null);
            while (next[p] < part.notes() && part.ms(next[p]) <= at) {
                int i = next[p]++;
                if (performer == null || member() && p != state.part()) {
                    flashes[p + 1] = System.nanoTime();
                }
                if (!mute && at - part.ms(i) <= TOO_LATE_MS) {
                    sound(level, new Due(0, performer == null ? -1 : performer.entityId(),
                            performer == null ? null : Instrument.byOrdinal(performer.instrument()),
                            part.voiceId(), part.pitch(i), part.velocity(i), 1.0F));
                }
            }
        }
    }

    /** Counts what the local player missed, and turns the light of a bandmate red who missed a gem. */
    private void watch(double now) {
        Song.Part own = member() ? part() : null;
        while (own != null && cursor < own.gems().size() && own.gems().get(cursor).ms() + Grade.WINDOW_MS < now) {
            if (!judged.get(cursor)) {
                judge(Grade.MISS);
            }
            cursor++;
        }
        for (int p = 0; p < song.playable(); p++) {
            List<Song.Gem> gems = song.parts().get(p).gems();
            while (seen[p] < gems.size() && gems.get(seen[p]).ms() + SEEN_MS < now) {
                int gem = seen[p]++;
                for (StageStatePayload.Performer one : state.band()) {
                    BitSet got = hits.get(one.entityId());
                    if (one.part() == p && (got == null || !got.get(gem))) {
                        lights.put(one.entityId(), new Light(Grade.MISS));
                    }
                }
            }
        }
    }

    private void sound(ClientLevel level, Due note) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.0;
        double z = pos.getZ() + 0.5;
        Entity performer = note.entityId() < 0 ? null : level.getEntity(note.entityId());
        String voice = note.voice();
        int pitch = note.pitch();
        if (performer != null) {
            x = performer.getX();
            y = performer.getEyeY();
            z = performer.getZ();
        }
        if (note.instrument() != null) {
            voice = note.instrument().voiceId();
            pitch = note.instrument().fold(pitch);
        }
        if (ClientPlaybackEngine.playVoice(voice, pitch, note.velocity(), note.gain(), x, y, z, 0)
                && performer != null && note.instrument() != null && performer != Minecraft.getInstance().player) {
            PerformerNotes.glow(performer, note.instrument());
        }
    }

    // ------------------------------------------------------------------ what the HUD asks

    public StageStatePayload state() {
        return state;
    }

    public boolean member() {
        return state.is(StageStatePayload.MEMBER);
    }

    public boolean playing() {
        return phase(state) == StagePhase.PLAYING;
    }

    public boolean jam() {
        return state.mode() == StageMode.JAM.ordinal();
    }

    private static StagePhase phase(StageStatePayload state) {
        return StagePhase.byOrdinal(state.phase());
    }

    /** The stage's own time: what the band plays at this moment. */
    public double now() {
        return clock.now(System.nanoTime());
    }

    public double beatMs() {
        return jam() || song == null ? new JamClock(Math.max(JamClock.SLOWEST, state.tempo())).beat() : song.beatMs();
    }

    @Nullable Song song() {
        return song;
    }

    /** The local player's part, or null. */
    public Song.@Nullable Part part() {
        return song == null || state.part() >= song.playable() ? null : song.parts().get(state.part());
    }

    int cursor() {
        return cursor;
    }

    boolean judged(int gem) {
        return judged.get(gem);
    }

    public Tally tally() {
        return tally;
    }

    @Nullable Grade shown(long forNanos) {
        return System.nanoTime() - shownAt < forNanos ? shown : null;
    }

    @Nullable Tally result(long forNanos) {
        return result != null && System.nanoTime() - resultAt < forNanos ? result : null;
    }

    @Nullable Light light(int entityId) {
        return lights.get(entityId);
    }

    private StageStatePayload.@Nullable Performer performer(int part) {
        for (StageStatePayload.Performer one : state.band()) {
            if (one.part() == part) {
                return one;
            }
        }
        return null;
    }

    private @Nullable Instrument instrument(int entityId) {
        for (StageStatePayload.Performer one : state.band()) {
            if (one.entityId() == entityId) {
                return Instrument.byOrdinal(one.instrument());
            }
        }
        return null;
    }
}
