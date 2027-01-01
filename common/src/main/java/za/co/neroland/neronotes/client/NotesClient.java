package za.co.neroland.neronotes.client;

import java.util.List;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.block.entity.BeatLightBlockEntity;
import za.co.neroland.neronotes.client.play.BeatLights;
import za.co.neroland.neronotes.client.play.NoteKeys;
import za.co.neroland.neronotes.client.play.PerformerNotes;
import za.co.neroland.neronotes.client.play.PlayHud;
import za.co.neroland.neronotes.client.play.Playing;
import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.menu.NeroNotesMenus;
import za.co.neroland.neronotes.network.BandClientHandlers;
import za.co.neroland.neronotes.client.play.StageClient;
import za.co.neroland.neronotes.network.DeskPlayersPayload;
import za.co.neroland.neronotes.network.JamEchoPayload;
import za.co.neroland.neronotes.network.PerformerNotePayload;
import za.co.neroland.neronotes.network.StageHitPayload;
import za.co.neroland.neronotes.network.StageScorePayload;
import za.co.neroland.neronotes.network.StageStatePayload;

/** Everything the three loaders' client entry points call, so each of them only binds it. */
public final class NotesClient {

    /** The one layer of the HUD. */
    public static final Identifier HUD_ID = Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, "play_hud");

    /** How a loader registers the screen of a menu. */
    public interface Screens {
        <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                MenuScreens.ScreenConstructor<M, S> constructor);
    }

    private NotesClient() {
    }

    /** Puts the client's own handlers behind the payloads. */
    public static void install() {
        ClientPlaybackEngine.install();
        ClientSequencerState.install();
        ClientExchangerState.install();
        BandClientHandlers.install(new BandClientHandlers.Client() {
            @Override
            public void use(Instrument instrument) {
                Playing.toggle(instrument);
            }

            @Override
            public void performerNote(PerformerNotePayload payload) {
                PerformerNotes.heard(payload);
            }

            @Override
            public void stage(StageStatePayload payload) {
                StageClient.state(payload);
            }

            @Override
            public void score(StageScorePayload payload) {
                StageClient.score(payload);
            }

            @Override
            public void hit(StageHitPayload payload) {
                StageClient.hit(payload);
            }

            @Override
            public void echo(JamEchoPayload payload) {
                StageClient.echo(payload);
            }

            @Override
            public void deskPlayers(DeskPlayersPayload payload) {
                StageClient.deskPlayers(payload);
            }
        });
    }

    public static void screens(Screens screens) {
        screens.add(NeroNotesMenus.SEQUENCER.get(), SequencerScreen::new);
        screens.add(NeroNotesMenus.DISK_PRESS.get(), DiskPressScreen::new);
        screens.add(NeroNotesMenus.DISK_EXCHANGER.get(), DiskExchangerScreen::new);
        screens.add(NeroNotesMenus.STAGE_DESK.get(), StageDeskScreen::new);
        screens.add(NeroNotesMenus.CUE_BOX.get(), CueBoxScreen::new);
    }

    public static List<KeyMapping> keys() {
        return NoteKeys.all();
    }

    /** At the end of every client tick. */
    public static void tick() {
        StageClient.pump();
        BeatLights.tick();
        Playing.tick(Minecraft.getInstance());
    }

    public static void renderHud(GuiGraphicsExtractor graphics) {
        StageClient.pump();
        PlayHud.render(graphics);
    }

    /** Leaving a world: nothing of one world may leak into the next. */
    public static void clear() {
        ClientPlaybackEngine.clearClientState();
        ClientSequencerState.clear();
        ClientExchangerState.clear();
        Playing.stop();
        StageClient.clear();
        BeatLightBlockEntity.forgetAll();
    }
}
