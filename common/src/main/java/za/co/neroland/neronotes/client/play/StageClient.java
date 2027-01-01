package za.co.neroland.neronotes.client.play;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.item.InstrumentItem;
import za.co.neroland.neronotes.network.DeskPlayersPayload;
import za.co.neroland.neronotes.network.JamEchoPayload;
import za.co.neroland.neronotes.network.NotesNetwork;
import za.co.neroland.neronotes.network.StageHitPayload;
import za.co.neroland.neronotes.network.StageScorePayload;
import za.co.neroland.neronotes.network.StageStatePayload;
import za.co.neroland.neronotes.score.ScoreFormatException;

/** Every stage this client hears. Memory only. */
public final class StageClient {

    static final Identifier COUNT = Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, "stage.count");

    static final Identifier CLAP = Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, "crowd.clap");
    static final Identifier CHEER = Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, "crowd.cheer");

    private static final Map<BlockPos, StageView> STAGES = new HashMap<>();
    /** Scores come before the first word about a stage does. */
    private static final Map<BlockPos, StageScorePayload> EARLY = new HashMap<>();
    private static @Nullable DeskPlayersPayload players;

    private StageClient() {
    }

    public static void state(StageStatePayload payload) {
        if (payload.is(StageStatePayload.GONE)) {
            STAGES.remove(payload.stage());
            EARLY.remove(payload.stage());
            return;
        }
        StageView view = STAGES.get(payload.stage());
        boolean played = view != null && view.member() && view.playing();
        int part = view == null ? StageStatePayload.NO_PART : view.state().part();
        if (view == null) {
            view = new StageView(payload);
            STAGES.put(payload.stage(), view);
            StageScorePayload early = EARLY.remove(payload.stage());
            if (early != null) {
                score(early);
            }
        } else {
            view.update(payload);
        }
        if (!view.member()) {
            return;
        }
        if (view.jam()) {
            Playing.fit(payload.is(StageStatePayload.MINOR));
        }
        boolean tookPart = payload.part() != StageStatePayload.NO_PART && payload.part() != part;
        Minecraft minecraft = Minecraft.getInstance();
        if ((tookPart || view.playing() && !played) && Playing.instrument() == null && minecraft.player != null) {
            Instrument held = InstrumentItem.heldBy(minecraft.player);
            if (held != null) {
                Playing.toggle(held);
            }
        }
    }

    public static void score(StageScorePayload payload) {
        StageView view = STAGES.get(payload.stage());
        if (view == null) {
            EARLY.put(payload.stage(), payload);
            return;
        }
        try {
            view.score(payload.song(), NotesNetwork.decodeScoreFromWire(payload.score()));
        } catch (ScoreFormatException malformed) {
            NeroNotesCommon.LOGGER.warn("[NeroNotes] a stage's song could not be read");
        }
    }

    public static void hit(StageHitPayload payload) {
        StageView view = STAGES.get(payload.stage());
        if (view != null) {
            view.hit(payload);
        }
    }

    public static void echo(JamEchoPayload payload) {
        StageView view = STAGES.get(payload.stage());
        if (view != null) {
            view.echo(payload);
        }
    }

    public static void deskPlayers(DeskPlayersPayload payload) {
        players = payload;
    }

    /** Who stands near the desk whose menu is open. */
    public static List<DeskPlayersPayload.Row> deskPlayers(int containerId) {
        return players == null || players.containerId() != containerId ? List.of() : players.rows();
    }

    /** The stage whose band the local player is in. */
    public static @Nullable StageView own() {
        for (StageView view : STAGES.values()) {
            if (view.member()) {
                return view;
            }
        }
        return null;
    }

    public static Collection<StageView> all() {
        return STAGES.values();
    }

    public static void pump() {
        STAGES.values().forEach(StageView::pump);
    }

    public static void clear() {
        STAGES.clear();
        EARLY.clear();
        players = null;
    }
}
