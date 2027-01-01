package za.co.neroland.neronotes.band;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.nerolandcore.economy.CoreCurrencies;
import za.co.neroland.nerolandcore.economy.CurrencyApi;
import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.block.entity.StageDeskBlockEntity;
import za.co.neroland.neronotes.config.NeroNotesConfig;
import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.integration.NotesDeeds;
import za.co.neroland.neronotes.integration.NotesMilestoneRules;
import za.co.neroland.neronotes.integration.NotesMilestones;
import za.co.neroland.neronotes.item.DiskContents;
import za.co.neroland.neronotes.item.InstrumentItem;
import za.co.neroland.neronotes.network.JamEchoPayload;
import za.co.neroland.neronotes.network.StageHitPayload;
import za.co.neroland.neronotes.network.StageScorePayload;
import za.co.neroland.neronotes.network.StageStatePayload;
import za.co.neroland.neronotes.platform.Services;
import za.co.neroland.neronotes.score.ScoreCodec;
import za.co.neroland.neronotes.score.ScoreFormatException;
import za.co.neroland.neronotes.signal.ResonanceService;

/**
 * One stage in use: its band, what it plays and how it goes. The desk's block entity ticks it. The server decides who
 * plays, when a song starts and what a hit was worth; the clients work out the music from the score and the stage time.
 */
public final class Stage {

    public static final int REACH = 16;
    public static final int MOST_PLAYERS = 16;
    private static final int TOO_FAR = 20;

    /** Listeners hear the real performance this much later, so that every hit has arrived by then. */
    public static final int LISTENER_DELAY_MS = 500;

    private static final int LATE_MS = 1500;
    private static final int EARLY_MS = 150;
    private static final int COUNT_IN = 4;
    private static final double SHORTEST_COUNT_MS = 2000;
    private static final double BREAK_MS = 4000;
    private static final int RESYNC_TICKS = 40;
    private static final int LOOK_TICKS = 10;

    /** One player in the band. */
    private static final class Member {
        private int part = -1;
        private int instrument = 255;
        private int cursor;
        private final BitSet hits = new BitSet();
        private Tally tally = new Tally();
    }

    private final ServerLevel level;
    private final BlockPos pos;
    private final StageDeskBlockEntity desk;
    private final Map<UUID, Member> band = new LinkedHashMap<>();
    private final Set<UUID> invited = new HashSet<>();
    /** Who is near enough to hear it, with the number of the song whose score they have. */
    private final Map<UUID, Integer> viewers = new HashMap<>();

    private StagePhase phase = StagePhase.IDLE;
    private StageMode mode = StageMode.SONG;
    private StageTime time = new StageTime(0, 0);
    private @Nullable Song song;
    private byte[] score = new byte[0];
    private String title = "";
    private int songId;
    private int slot = -1;
    private int speed = 100;
    private JamClock jam = new JamClock(JamClock.USUAL);
    private Applause applause = new Applause();
    private final Crowd crowd;
    /** Who played a song of this concert well enough for it to count. Memory only. */
    private final Set<UUID> played = new HashSet<>();
    private boolean concert;
    private boolean changed;
    private int ticks;

    public Stage(ServerLevel level, BlockPos pos, StageDeskBlockEntity desk) {
        this.level = level;
        this.pos = pos.immutable();
        this.desk = desk;
        this.crowd = new Crowd(level, this.pos);
        this.songId = level.getRandom().nextInt();
        Stages.add(this);
    }

    public ServerLevel level() {
        return level;
    }

    public StageDeskBlockEntity desk() {
        return desk;
    }

    public String title() {
        return title;
    }

    public BlockPos pos() {
        return pos;
    }

    public StagePhase phase() {
        return phase;
    }

    public StageMode mode() {
        return mode;
    }

    public @Nullable Song song() {
        return song;
    }

    public JamClock jamClock() {
        return jam;
    }

    /** Milliseconds from the first beat; negative during the count-in. */
    public double position() {
        return time.position();
    }

    public boolean concert() {
        return concert;
    }

    public Applause applause() {
        return applause;
    }

    public int players() {
        return band.size();
    }

    public boolean has(UUID player) {
        return band.containsKey(player);
    }

    public boolean invited(UUID player) {
        return invited.contains(player);
    }

    public int part(UUID player) {
        Member member = band.get(player);
        return member == null ? -1 : member.part;
    }

    /** Whether anybody plays this part, so that the stage itself does not. */
    public boolean taken(int part) {
        return band.values().stream().anyMatch(member -> member.part == part);
    }

    // ------------------------------------------------------------------ the band

    /** A player joins; answers what stands in the way, or null. */
    public @Nullable String join(ServerPlayer player) {
        UUID id = player.getUUID();
        if (band.containsKey(id)) {
            return null;
        }
        if (!desk.open() && !desk.mayEdit(player) && !invited.contains(id)) {
            return "neronotes.stage.invited_only";
        }
        if (!near(player, REACH)) {
            return "neronotes.stage.too_far";
        }
        if (band.size() >= MOST_PLAYERS) {
            return "neronotes.stage.full";
        }
        Stage other = Stages.of(id);
        if (other != null) {
            other.leave(id);
        }
        invited.remove(id);
        Member member = new Member();
        band.put(id, member);
        look(player, member);
        Stages.joined(id, this);
        viewers.putIfAbsent(id, songId - 1);
        tell(id, Component.translatable("neronotes.stage.joined"));
        changed = true;
        return null;
    }

    /** A player takes a part, or gives it back when it was theirs already. Joins the band first. */
    public @Nullable String take(ServerPlayer player, int part) {
        String refused = join(player);
        Member member = band.get(player.getUUID());
        if (refused != null || member == null) {
            return refused;
        }
        member.part = member.part == part || part < 0 || part >= Song.PARTS ? -1 : part;
        begin(member);
        changed = true;
        return null;
    }

    public void leave(UUID player) {
        if (band.remove(player) != null) {
            Stages.left(player);
            tell(player, Component.translatable("neronotes.stage.left"));
            changed = true;
            if (band.isEmpty()) {
                stop();
            }
        }
    }

    public void invite(ServerPlayer guest) {
        if (!band.containsKey(guest.getUUID()) && invited.add(guest.getUUID())) {
            guest.sendSystemMessage(Component.translatable("neronotes.stage.invited"));
        }
    }

    void forget(UUID player) {
        played.remove(player);
        invited.remove(player);
        viewers.remove(player);
        if (band.remove(player) != null) {
            changed = true;
            if (band.isEmpty()) {
                stop();
            }
        }
    }

    // ------------------------------------------------------------------ playing

    /** Starts the set list or the jam; answers what stands in the way, or null. */
    public @Nullable String start() {
        if (phase != StagePhase.IDLE) {
            return null;
        }
        if (band.isEmpty()) {
            return "neronotes.stage.no_band";
        }
        mode = desk.mode();
        slot = -1;
        if (mode == StageMode.SONG && !next()) {
            return "neronotes.stage.no_disk";
        }
        if (!ResonanceService.tryStartStage(level, pos)) {
            song = null;
            return "neronotes.resonator.channel_busy";
        }
        concert = desk.concert();
        applause = new Applause();
        played.clear();
        if (mode == StageMode.JAM) {
            jam = new JamClock(desk.tempo());
            title = "";
            songId++;
            time = new StageTime(-Math.max(SHORTEST_COUNT_MS, jam.bar()), System.nanoTime());
        }
        phase = StagePhase.PLAYING;
        changed = true;
        desk.playing(true);
        return null;
    }

    /** Puts the next disk on. */
    private boolean next() {
        while (++slot < StageDeskBlockEntity.DISKS) {
            DiskContents disk = desk.disk(slot);
            if (disk == null) {
                continue;
            }
            speed = desk.speed();
            Song laid = Song.of(disk.score(), speed);
            if (laid.lengthMs() <= 0) {
                continue;
            }
            try {
                score = ScoreCodec.toBytes(disk.score(), ScoreCodec.HARD_BUDGET_CEILING_BYTES);
            } catch (ScoreFormatException tooBig) {
                continue;
            }
            song = laid;
            title = disk.title().length() > StageStatePayload.TITLE
                    ? disk.title().substring(0, StageStatePayload.TITLE) : disk.title();
            songId++;
            double count = laid.beatMs() * COUNT_IN;
            while (count < SHORTEST_COUNT_MS) {
                count += laid.beatMs() * COUNT_IN;
            }
            time = new StageTime(-Math.min(count, SHORTEST_COUNT_MS * 4), System.nanoTime());
            for (Member member : band.values()) {
                member.tally = new Tally();
                begin(member);
            }
            return true;
        }
        return false;
    }

    /** Whoever comes in during a song starts at the next gem. */
    private void begin(Member member) {
        member.hits.clear();
        member.cursor = 0;
        if (song != null && member.part >= 0 && member.part < song.playable()) {
            List<Song.Gem> gems = song.parts().get(member.part).gems();
            double from = phase == StagePhase.PLAYING ? time.position() : Double.NEGATIVE_INFINITY;
            while (member.cursor < gems.size() && gems.get(member.cursor).ms() < from) {
                member.cursor++;
            }
        }
    }

    public void stop() {
        if (phase != StagePhase.IDLE) {
            phase = StagePhase.IDLE;
            crowd.goHome();
            concert = false;
            song = null;
            changed = true;
            ResonanceService.stopStage(level, pos);
            desk.playing(false);
        }
    }

    void hit(ServerPlayer player, int ofSong, int gemIndex, int offset) {
        Member member = band.get(player.getUUID());
        if (member == null || phase != StagePhase.PLAYING || song == null || ofSong != songId
                || member.part < 0 || member.part >= song.playable() || Math.abs(offset) > Grade.WINDOW_MS) {
            return;
        }
        List<Song.Gem> gems = song.parts().get(member.part).gems();
        if (gemIndex < member.cursor || gemIndex >= gems.size() || member.hits.get(gemIndex)) {
            return;
        }
        double late = time.advance(System.nanoTime()) - (gems.get(gemIndex).ms() + offset);
        if (late < -EARLY_MS || late > LATE_MS || NotePlay.mayPlay(player) == null) {
            return;
        }
        member.hits.set(gemIndex);
        judge(member, Grade.of(offset));
        send(player.getUUID(), new StageHitPayload(pos, songId, player.getId(), member.part, gemIndex, offset));
    }

    void jam(ServerPlayer player, int pitch, double ms) {
        if (!band.containsKey(player.getUUID()) || phase != StagePhase.PLAYING || mode != StageMode.JAM) {
            return;
        }
        double late = time.advance(System.nanoTime()) - ms;
        if (!(late >= -EARLY_MS) || late > LATE_MS) { // also refuses a number that is none
            return;
        }
        Instrument instrument = NotePlay.mayPlay(player);
        if (instrument == null || !instrument.reaches(pitch)) {
            return;
        }
        if (concert) {
            applause.add(Grade.OK, band.size()); // a jam has no score: playing along is enough
        }
        send(player.getUUID(), new JamEchoPayload(pos, player.getId(), instrument.ordinal(), pitch, jam.echo(ms)));
    }

    private void judge(Member member, Grade grade) {
        member.tally.add(grade);
        if (concert) {
            applause.add(grade, band.size());
        }
    }

    // ------------------------------------------------------------------ every tick

    public void tick() {
        ticks++;
        if (ticks % LOOK_TICKS == 0) {
            lookAround();
        }
        if (phase != StagePhase.IDLE) {
            double at = time.advance(System.nanoTime());
            if (phase == StagePhase.BREAK && at >= 0) {
                if (next()) {
                    phase = StagePhase.PLAYING;
                } else {
                    given();
                    stop();
                }
                changed = true;
            } else if (phase == StagePhase.PLAYING && mode == StageMode.SONG && song != null) {
                sweep(at);
                if (at > song.lengthMs() + LATE_MS + Grade.WINDOW_MS) {
                    performed();
                    phase = StagePhase.BREAK;
                    time = new StageTime(hasMore() ? -BREAK_MS : 0, System.nanoTime());
                    changed = true;
                }
            }
        }
        if (concert && phase != StagePhase.IDLE) {
            gather();
        }
        crowd.walkHome();
        if (changed || phase == StagePhase.PLAYING && ticks % RESYNC_TICKS == 0) {
            changed = false;
            sync();
        }
    }

    private void gather() {
        if (!NeroNotesConfig.CONCERT_CROWD.get()) {
            return;
        }
        double at = phase == StagePhase.PLAYING ? time.position() : 0;
        double farthest = 0;
        for (UUID player : band.keySet()) {
            if (level.getPlayerByUUID(player) instanceof ServerPlayer one) {
                farthest = Math.max(farthest, Math.sqrt(one.distanceToSqr(Vec3.atBottomCenterOf(pos))));
            }
        }
        crowd.tick(CrowdRules.front(farthest), applause.crowd(NeroNotesConfig.CONCERT_LISTENERS.get()),
                CrowdRules.bob(at, mode == StageMode.JAM || song == null ? jam.beat() : song.beatMs()),
                CrowdRules.cheers(applause.percent()));
    }

    /** A song is over: what each player did in it counts towards their own milestones. */
    private void performed() {
        int playing = 0;
        for (Member member : band.values()) {
            playing += member.tally.hits() > 0 ? 1 : 0;
        }
        for (Map.Entry<UUID, Member> entry : band.entrySet()) {
            if (entry.getValue().tally.hits() > 0) {
                NotesMilestones.performed(level.getServer(), entry.getKey(), playing, entry.getValue().tally.percent(),
                        concert, crowd.size(), NeroNotesConfig.CONCERT_LISTENERS.get());
                if (NotesMilestoneRules.counts(entry.getValue().tally.percent(), concert)) {
                    played.add(entry.getKey());
                }
            }
        }
    }

    /** The last song of a concert is over: it counts for everybody still in the band who played their part in it. */
    private void given() {
        for (UUID player : band.keySet()) {
            if (played.contains(player)) {
                NotesDeeds.report(level.getServer(), player, NotesDeeds.CONCERT_GIVEN);
            }
        }
        played.clear();
    }

    boolean hears(UUID mob) {
        return crowd.has(mob);
    }

    /** What a tip costs here right now, or 0 when nobody can give one. */
    public static int tipAmount() {
        return CurrencyApi.hasRealProvider() ? NeroNotesConfig.CONCERT_TIP.get() : 0;
    }

    /** One tip from somebody in the audience, shared by the band. Only the sum is kept; the band is never told who. */
    public @Nullable String tip(ServerPlayer giver) {
        int amount = tipAmount();
        UUID from = giver.getUUID();
        if (amount <= 0 || !concert || phase == StagePhase.IDLE || band.isEmpty() || band.containsKey(from)) {
            return "neronotes.stage.tip.not_now";
        }
        if (CurrencyApi.getBalance(from, CoreCurrencies.CREDITS) < amount) {
            return "neronotes.stage.tip.too_little";
        }
        List<UUID> players = List.copyOf(band.keySet());
        int[] shares = CrowdRules.share(amount, players.size());
        int paid = 0;
        for (int i = 0; i < shares.length; i++) {
            if (shares[i] > 0 && CurrencyApi.transfer(from, players.get(i), CoreCurrencies.CREDITS, shares[i],
                    NeroNotesCommon.MOD_ID, "concert_tip")) {
                paid += shares[i];
            }
        }
        desk.tipped(paid);
        return paid > 0 ? "neronotes.stage.tip.thanks" : "neronotes.stage.tip.too_little";
    }

    private boolean hasMore() {
        for (int i = slot + 1; i < StageDeskBlockEntity.DISKS; i++) {
            if (desk.disk(i) != null) {
                return true;
            }
        }
        return false;
    }

    /** Gems whose hit would have arrived by now were missed. */
    private void sweep(double at) {
        for (Member member : band.values()) {
            if (song == null || member.part < 0 || member.part >= song.playable()) {
                continue;
            }
            List<Song.Gem> gems = song.parts().get(member.part).gems();
            while (member.cursor < gems.size()
                    && gems.get(member.cursor).ms() + LATE_MS + Grade.WINDOW_MS < at) {
                if (!member.hits.get(member.cursor)) {
                    judge(member, Grade.MISS);
                }
                member.cursor++;
            }
        }
    }

    private void look(ServerPlayer player, Member member) {
        Instrument held = InstrumentItem.heldBy(player);
        if (held != null && held.ordinal() != member.instrument) {
            member.instrument = held.ordinal();
            changed = true;
        }
    }

    private void lookAround() {
        for (UUID id : List.copyOf(band.keySet())) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player == null || !player.isAlive() || player.isSpectator() || !near(player, TOO_FAR)) {
                leave(id);
            } else {
                look(player, band.get(id));
            }
        }
        boolean heard = !band.isEmpty();
        int range = ResonanceService.emitRangeBlocks();
        for (ServerPlayer player : level.players()) {
            if (heard && !viewers.containsKey(player.getUUID()) && near(player, range)) {
                viewers.put(player.getUUID(), songId - 1);
                sync(player);
            }
        }
        viewers.keySet().removeIf(id -> {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && heard && near(player, range + 8)) {
                return false;
            }
            if (player != null) {
                Services.network().sendToPlayer(player, StageStatePayload.gone(pos));
            }
            return true;
        });
    }

    private boolean near(ServerPlayer player, int range) {
        return player.level() == level && player.distanceToSqr(Vec3.atCenterOf(pos)) <= (double) range * range;
    }

    // ------------------------------------------------------------------ telling the clients

    private void sync() {
        for (UUID id : List.copyOf(viewers.keySet())) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                sync(player);
            }
        }
    }

    private void sync(ServerPlayer player) {
        UUID id = player.getUUID();
        Member own = band.get(id);
        if (song != null && phase == StagePhase.PLAYING && viewers.getOrDefault(id, songId) != songId) {
            viewers.put(id, songId);
            Services.network().sendToPlayer(player, new StageScorePayload(pos, songId, score));
        }
        List<StageStatePayload.Performer> performers = new ArrayList<>();
        for (Map.Entry<UUID, Member> entry : band.entrySet()) {
            ServerPlayer performer = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (performer != null) {
                performers.add(new StageStatePayload.Performer(performer.getId(),
                        entry.getValue().part & 255, entry.getValue().instrument));
            }
        }
        int flags = (own != null ? StageStatePayload.MEMBER : 0) | (desk.owns(id) ? StageStatePayload.OWN : 0)
                | (desk.minor() ? StageStatePayload.MINOR : 0) | (concert ? StageStatePayload.CONCERT : 0);
        Services.network().sendToPlayer(player, new StageStatePayload(pos, flags,
                (phase == StagePhase.IDLE ? desk.mode() : mode).ordinal(), phase.ordinal(),
                own == null ? StageStatePayload.NO_PART : own.part & 255, speed, desk.key(), jam.tempo(), songId,
                phase == StagePhase.PLAYING ? time.advance(System.nanoTime()) : 0, title, applause.percent(),
                listeners(), performers));
    }

    private int listeners() {
        return Math.min(255, crowd.size());
    }

    /** The desk's settings changed. */
    public void settings() {
        changed = true;
    }

    private void send(UUID except, CustomPacketPayload payload) {
        for (UUID id : viewers.keySet()) {
            ServerPlayer player = id.equals(except) ? null : level.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                Services.network().sendToPlayer(player, payload);
            }
        }
    }

    private void tell(UUID id, Component message) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        if (player != null) {
            player.sendSystemMessage(message);
        }
    }

    /** The desk is gone or out of reach. Touches nothing in the world, so it is safe while a chunk unloads. */
    public void close() {
        if (phase != StagePhase.IDLE) {
            phase = StagePhase.IDLE;
            ResonanceService.stopStage(level, pos);
        }
        concert = false;
        crowd.forget();
        Stages.remove(this);
        band.keySet().forEach(Stages::left);
        band.clear();
        for (UUID id : viewers.keySet()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                Services.network().sendToPlayer(player, StageStatePayload.gone(pos));
            }
        }
        viewers.clear();
    }

    /** Nobody plays, nobody is invited and nobody listens. */
    public boolean idle() {
        return band.isEmpty() && invited.isEmpty() && viewers.isEmpty() && phase == StagePhase.IDLE && crowd.gone();
    }
}
