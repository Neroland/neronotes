package za.co.neroland.neronotes.band;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.instrument.Scale;
import za.co.neroland.neronotes.score.Score;

/**
 * A disk's music laid out for a band: every layer is a part, with the time of each note in milliseconds
 * from the first beat, and the gems a player hits. Plain Java and the same on the server and on every client,
 * so only the score itself ever has to be sent.
 */
public final class Song {

    /** How many layers players can take. Further layers are always played by the stage. */
    public static final int PARTS = 4;
    public static final int LANES = 8;

    /** Notes this close to the last gem belong to it, so that nobody has to hit ten keys a second. */
    private static final double JOIN_MS = 200.0;

    public static final int SLOWEST = 50;
    public static final int FASTEST = 150;
    public static final int SPEED_STEP = 10;

    private final List<Part> parts;
    private final double beatMs;
    private final double lengthMs;

    private Song(List<Part> parts, double beatMs, double lengthMs) {
        this.parts = parts;
        this.beatMs = beatMs;
        this.lengthMs = lengthMs;
    }

    /** The song of a score at a speed in percent. A loop is played once, up to its end. */
    public static Song of(Score score, int speed) {
        double tickMs = 60_000.0 / (score.tempoBpm() * (Math.max(1, speed) / 100.0) * score.ticksPerBeat());
        int end = score.hasLoop() ? score.loopEndTick() : Integer.MAX_VALUE;
        List<Part> parts = new ArrayList<>();
        double length = 0;
        for (Score.Layer layer : score.layers()) {
            List<Score.Note> notes = new ArrayList<>();
            for (Score.Note note : layer.notes()) {
                if (note.tick() < end) {
                    notes.add(note);
                    length = Math.max(length, (note.tick() + (double) Math.max(1, note.lengthTicks())) * tickMs);
                }
            }
            notes.sort((a, b) -> a.tick() != b.tick() ? Integer.compare(a.tick(), b.tick())
                    : Integer.compare(a.pitch(), b.pitch()));
            parts.add(new Part(layer.voiceId(), notes, tickMs));
        }
        if (score.hasLoop()) {
            length = score.loopEndTick() * tickMs;
        }
        return new Song(List.copyOf(parts), tickMs * score.ticksPerBeat(), length);
    }

    public List<Part> parts() {
        return parts;
    }

    /** How many parts players can take. */
    public int playable() {
        return Math.min(PARTS, parts.size());
    }

    public double beatMs() {
        return beatMs;
    }

    public double lengthMs() {
        return lengthMs;
    }

    /** One thing to hit: the notes {@code from} up to, not including, {@code to}, starting at {@code ms}. */
    public record Gem(int index, double ms, int lane, int from, int to) {
    }

    /** One layer of the song. */
    public static final class Part {

        private final String voiceId;
        private final double[] ms;
        private final int[] pitch;
        private final int[] velocity;
        private final List<Gem> gems;
        private final int[] lanePitch = new int[LANES];

        private Part(String voiceId, List<Score.Note> notes, double tickMs) {
            this.voiceId = voiceId;
            this.ms = new double[notes.size()];
            this.pitch = new int[notes.size()];
            this.velocity = new int[notes.size()];
            for (int i = 0; i < notes.size(); i++) {
                Score.Note note = notes.get(i);
                ms[i] = note.tick() * tickMs;
                pitch[i] = note.pitch();
                velocity[i] = note.velocity();
            }
            this.gems = List.copyOf(cut());
        }

        private List<Gem> cut() {
            List<int[]> ranges = new ArrayList<>();
            int from = 0;
            for (int i = 1; i <= ms.length; i++) {
                if (i == ms.length || ms[i] - ms[from] >= JOIN_MS - 0.001) {
                    ranges.add(new int[] {from, i, top(from, i)});
                    from = i;
                }
            }
            int[] tops = ranges.stream().mapToInt(range -> range[2]).distinct().sorted().toArray();
            Instrument instrument = Instrument.ofVoice(voiceId);
            boolean drums = instrument != null && instrument.drums();
            List<Gem> cut = new ArrayList<>(ranges.size());
            for (int i = 0; i < ranges.size() && ms.length > 0; i++) {
                int[] range = ranges.get(i);
                cut.add(new Gem(i, ms[range[0]], drums ? Instrument.drumPad(range[2])
                        : lane(Arrays.binarySearch(tops, range[2]), tops.length), range[0], range[1]));
            }
            if (drums) {
                Arrays.setAll(lanePitch, pad -> instrument.pitch(pad, Scale.MAJOR, 0, 0));
                return cut;
            }
            Arrays.fill(lanePitch, -1);
            for (int rank = 0; rank < tops.length; rank++) {
                lanePitch[lane(rank, tops.length)] = tops[rank];
            }
            int[] known = lanePitch.clone();
            for (int lane = 0; lane < LANES; lane++) {
                lanePitch[lane] = nearest(known, lane);
            }
            return cut;
        }

        private int top(int from, int to) {
            int top = pitch[from];
            // The first moment of the gem decides its lane, not what follows inside it.
            for (int i = from + 1; i < to && ms[i] - ms[from] < 1.0; i++) {
                top = Math.max(top, pitch[i]);
            }
            return top;
        }

        private static int lane(int rank, int count) {
            return count <= LANES ? rank + (LANES - count) / 2 : rank * LANES / count;
        }

        private static int nearest(int[] known, int lane) {
            for (int away = 0; away < LANES; away++) {
                if (lane - away >= 0 && known[lane - away] >= 0) {
                    return known[lane - away];
                }
                if (lane + away < LANES && known[lane + away] >= 0) {
                    return known[lane + away];
                }
            }
            return 60;
        }

        public String voiceId() {
            return voiceId;
        }

        public int notes() {
            return ms.length;
        }

        public double ms(int note) {
            return ms[note];
        }

        public int pitch(int note) {
            return pitch[note];
        }

        public int velocity(int note) {
            return velocity[note];
        }

        public List<Gem> gems() {
            return gems;
        }

        /** The note a lane plays when there was nothing to hit in it. */
        public int lanePitch(int lane) {
            return lanePitch[lane];
        }
    }
}
