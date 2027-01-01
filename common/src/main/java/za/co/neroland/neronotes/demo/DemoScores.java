package za.co.neroland.neronotes.demo;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.neronotes.command.GalleryDemoScore;
import za.co.neroland.neronotes.score.Score;
import za.co.neroland.neronotes.score.Score.Layer;
import za.co.neroland.neronotes.score.Score.Note;

/**
 * The music in NeroNotes' demo-world exhibit: the stage piece its Resonator loops, and three short pieces for the
 * shared library and the pressed disks. Plain data, always the same, on the 50 ms game-tick grid (150 BPM x 4).
 */
public final class DemoScores {

    /** One library piece: its title, the voice family on its label, and the music. */
    public record Piece(String title, String familyId, Score score) {
    }

    private static final int BAR = 16;
    private static final int LOOP = 4 * BAR;

    /** Chord roots of the stage piece's four bars, as in {@link GalleryDemoScore}. */
    private static final int[] ROOTS = {36, 41, 43, 39};

    private DemoScores() {
    }

    /**
     * The gallery groove with a drone and a pad under it, so six of the seven families flare on the stage. The
     * synth-texture family stays silent: a Resonant Block takes the pitch of every note its family plays nearby,
     * which would undo the tuning of the chimes at the next stop.
     */
    public static Score stage() {
        List<Note> drone = new ArrayList<>();
        List<Note> pad = new ArrayList<>();
        for (int bar = 0; bar < 4; bar++) {
            drone.add(new Note(bar * BAR, ROOTS[bar], 60, 8));
            pad.add(new Note(bar * BAR + 8, ROOTS[bar] + 12, 50, 8));
        }
        List<Layer> layers = new ArrayList<>(GalleryDemoScore.build().layers());
        layers.add(new Layer("neronotes:reactor_drone", drone));
        layers.add(new Layer("neronotes:grav_pad", pad));
        return score(layers);
    }

    /** What lies on the demo stage's desk: a part each for drums, bass, lead and strings, about 40 seconds long. */
    public static Score song() {
        int bars = 24;
        int[][] tune = {{72, 75, 79, 75}, {77, 80, 77, 72}, {79, 82, 79, 77}, {75, 79, 75, 74}};
        List<Note> drums = new ArrayList<>();
        List<Note> bass = new ArrayList<>();
        List<Note> lead = new ArrayList<>();
        List<Note> strings = new ArrayList<>();
        for (int bar = 0; bar < bars; bar++) {
            int start = bar * BAR;
            int root = ROOTS[bar % ROOTS.length];
            for (int beat = 0; beat < 4; beat++) {
                drums.add(new Note(start + beat * 4, beat % 2 == 0 ? 36 : 47, 110, 2));
                if (bar >= 4) {
                    drums.add(new Note(start + beat * 4 + 2, 56, 70, 2));
                }
            }
            for (int step : new int[] {0, 6, 8, 14}) {
                bass.add(new Note(start + step, step == 14 ? root - 5 : root, 100, 4));
            }
            if (bar >= 4) {
                for (int beat = 0; beat < 4; beat++) {
                    lead.add(new Note(start + beat * 4, tune[bar % 4][bar % 8 < 4 ? beat : 3 - beat], 84, 4));
                }
            }
            if (bar >= 8) {
                strings.add(new Note(start, root + 36, 78, 8));
                strings.add(new Note(start + 8, root + 43, 78, 8));
            }
        }
        return new Score(Score.CURRENT_FORMAT_VERSION, GalleryDemoScore.TEMPO_BPM, GalleryDemoScore.TICKS_PER_BEAT,
                0, 0, List.of(new Layer("neronotes:plasma_kick", drums),
                new Layer("neronotes:void_bass", bass), new Layer("neronotes:pulse_lead", lead),
                new Layer("neronotes:crystal_pluck", strings)));
    }

    public static List<Piece> library() {
        return List.of(
                new Piece("Orbital Drift", "glassy_pluck", score(List.of(
                        arpeggio("neronotes:crystal_pluck", new int[] {72, 79, 84, 79}, 4, 84),
                        bass(new int[] {36, 36, 41, 43}, 8)))),
                new Piece("Reactor Pulse", "percussion", score(List.of(
                        kick(4),
                        bass(new int[] {33, 33, 36, 31}, 4),
                        arpeggio("neronotes:pulse_lead", new int[] {69, 72, 76, 72}, 2, 72)))),
                new Piece("Glass Nebula", "synth_texture", score(List.of(
                        arpeggio("neronotes:nebula_texture", new int[] {60, 64, 67, 71}, 4, 80),
                        arpeggio("neronotes:crystal_pluck", new int[] {84, 88, 91, 95}, 8, 64)))));
    }

    private static Score score(List<Layer> layers) {
        return new Score(Score.CURRENT_FORMAT_VERSION, GalleryDemoScore.TEMPO_BPM, GalleryDemoScore.TICKS_PER_BEAT,
                0, LOOP, List.copyOf(layers));
    }

    private static Layer arpeggio(String voice, int[] pitches, int step, int velocity) {
        List<Note> notes = new ArrayList<>();
        for (int tick = 0; tick < LOOP; tick += step) {
            notes.add(new Note(tick, pitches[tick / step % pitches.length], velocity, step));
        }
        return new Layer(voice, notes);
    }

    private static Layer bass(int[] roots, int step) {
        List<Note> notes = new ArrayList<>();
        for (int tick = 0; tick < LOOP; tick += step) {
            notes.add(new Note(tick, roots[tick / BAR], 100, step));
        }
        return new Layer("neronotes:void_bass", notes);
    }

    private static Layer kick(int step) {
        List<Note> notes = new ArrayList<>();
        for (int tick = 0; tick < LOOP; tick += step) {
            notes.add(new Note(tick, 36, 112, 2));
        }
        return new Layer("neronotes:plasma_kick", notes);
    }
}
