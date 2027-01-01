package za.co.neroland.neronotes.client.play;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.instrument.Scale;
import za.co.neroland.neronotes.item.InstrumentItem;
import za.co.neroland.neronotes.network.PlayNotePayload;
import za.co.neroland.neronotes.network.StageStatePayload;
import za.co.neroland.neronotes.platform.Services;

/** What the local player is playing: the instrument in the hand, its octave and its scale. Client memory only. */
public final class Playing {

    /** How long a struck key stays lit, in ticks. */
    private static final int LIT = 4;

    private static @Nullable Instrument instrument;
    private static int slot;
    private static int octave;
    private static Scale scale = Scale.MAJOR;
    private static final int[] lit = new int[Scale.NOTES];

    private Playing() {
    }

    /** The player used an instrument: begin, or stop. */
    public static void toggle(Instrument used) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (instrument == used) {
            stop();
            return;
        }
        instrument = used;
        slot = selected(player);
        octave = used.startOctave();
        NoteKeys.release();
    }

    public static void stop() {
        instrument = null;
        NoteKeys.release();
    }

    /** Whether the note keys play notes now. */
    public static boolean active() {
        return instrument != null && Minecraft.getInstance().gui.screen() == null;
    }

    public static @Nullable Instrument instrument() {
        return instrument;
    }

    private static int selected(LocalPlayer player) {
        //? if >=1.21.5 {
        return player.getInventory().getSelectedSlot();
        //?} else {
        /*return player.getInventory().selected;
        *///?}
    }

    static Scale scale() {
        return scale;
    }

    /** The root of the scale: the band's key in a jam, C otherwise. */
    static int key() {
        StageView stage = StageClient.own();
        return stage != null && stage.jam() ? stage.state().key() : 0;
    }

    static int octave() {
        return instrument == null ? 0 : instrument.clampOctave(octave, key());
    }

    static void octave(int by) {
        if (instrument != null) {
            octave = instrument.clampOctave(octave() + by, key());
        }
    }

    static void nextScale() {
        StageView stage = StageClient.own();
        scale = stage != null && stage.jam() ? scale.next(stage.state().is(StageStatePayload.MINOR)) : scale.next();
    }

    /** A jam has one key: switches to a scale that fits it. */
    static void fit(boolean minor) {
        scale = scale.fitting(minor);
    }

    static int pitch(int pad) {
        return instrument == null ? 0 : instrument.pitch(pad, scale, key(), octave());
    }

    public static boolean lit(int pad) {
        return lit[pad] > 0 || NoteKeys.down(pad);
    }

    /** A note key went down. The own note sounds here and now; the server tells the others. */
    static void strike(int pad) {
        Minecraft minecraft = Minecraft.getInstance();
        if (instrument == null || minecraft.player == null) {
            return;
        }
        lit[pad] = LIT;
        int pitch = pitch(pad);
        StageView stage = StageClient.own();
        if (stage != null && stage.strike(instrument, pad, pitch)) {
            return;
        }
        PerformerNotes.own(minecraft.player, instrument, pitch);
        Services.network().sendToServer(
                new PlayNotePayload(pitch));
    }

    /** At the end of a client tick. */
    public static void tick(Minecraft minecraft) {
        for (int pad = 0; pad < lit.length; pad++) {
            lit[pad] = Math.max(0, lit[pad] - 1);
        }
        LocalPlayer player = minecraft.player;
        if (instrument == null) {
            return;
        }
        if (player == null || !player.isAlive() || player.isSpectator() || selected(player) != slot
                || InstrumentItem.heldBy(player) != instrument) {
            stop();
            return;
        }
        if (minecraft.gui.screen() != null) {
            NoteKeys.release();
            return;
        }
        NoteKeys.tick();
    }
}
