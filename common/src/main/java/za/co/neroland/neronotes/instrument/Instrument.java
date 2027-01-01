package za.co.neroland.neronotes.instrument;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neronotes.voice.VoiceFamily;

/**
 * The seven instruments a player can hold, one for each voice family. Pure: which pitch a key gives is worked out here,
 * the same on the client that plays it and on the server that checks it. The order is sent over the network: append only.
 */
public enum Instrument {
    VOID_BASS("void_bass", "neronotes:void_bass", VoiceFamily.DEEP_BASS, 24, 48, 0),
    PULSE_KEYTAR("pulse_keytar", "neronotes:pulse_lead", VoiceFamily.HIGH_LEAD, 60, 96, 1),
    CRYSTAL_HARP("crystal_harp", "neronotes:crystal_pluck", VoiceFamily.GLASSY_PLUCK, 66, 102, 0),
    PLASMA_DRUMS("plasma_drums", "neronotes:plasma_kick", VoiceFamily.PERCUSSION, 24, 60, 0),
    GRAV_PAD("grav_pad", "neronotes:grav_pad", VoiceFamily.SUB_PAD, 36, 72, 1),
    REACTOR_HORN("reactor_horn", "neronotes:reactor_drone", VoiceFamily.LOW_DRONE, 24, 60, 1),
    NEBULA_SYNTH("nebula_synth", "neronotes:nebula_texture", VoiceFamily.SYNTH_TEXTURE, 48, 90, 1);

    /** What the drum keys hit: kick, snare, hat, high hat, low kick, tom, low snare, rim. */
    private static final int[] DRUM_PADS = {36, 47, 56, 60, 31, 41, 43, 51};

    private final String id;
    private final String voiceId;
    private final VoiceFamily family;
    private final int lowest;
    private final int highest;
    private final int startOctave;

    Instrument(String id, String voiceId, VoiceFamily family, int lowest, int highest, int startOctave) {
        this.id = id;
        this.voiceId = voiceId;
        this.family = family;
        this.lowest = lowest;
        this.highest = highest;
        this.startOctave = startOctave;
    }

    public String id() {
        return id;
    }

    public String voiceId() {
        return voiceId;
    }

    public VoiceFamily family() {
        return family;
    }

    public int lowest() {
        return lowest;
    }

    public int highest() {
        return highest;
    }

    /** The octave it starts in when a player picks it up. */
    public int startOctave() {
        return startOctave;
    }

    public String translationKey() {
        return "item.neronotes." + id;
    }

    /** Whether its keys are drums rather than the notes of a scale. */
    public boolean drums() {
        return this == PLASMA_DRUMS;
    }

    public static @Nullable Instrument byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : null;
    }

    /** The instrument of a voice, or null for a voice of a voice pack. */
    public static @Nullable Instrument ofVoice(String voiceId) {
        for (Instrument instrument : values()) {
            if (instrument.voiceId.equals(voiceId)) {
                return instrument;
            }
        }
        return null;
    }

    /** The pad of the drums that stands for a pitch: the nearest that is the same drum (kick, snare or hat). */
    public static int drumPad(int pitch) {
        int best = 0;
        for (int pad = 1; pad < DRUM_PADS.length; pad++) {
            if (drumDistance(pad, pitch) < drumDistance(best, pitch)) {
                best = pad;
            }
        }
        return best;
    }

    private static int drumDistance(int pad, int pitch) {
        int other = drum(DRUM_PADS[pad]) == drum(pitch) ? 0 : 128;
        return other + Math.abs(DRUM_PADS[pad] - pitch);
    }

    /** Which drum the Plasma Kick voice sounds like at a pitch: kick, snare or hat, as in {@code tools/gen_sounds.py}. */
    private static int drum(int pitch) {
        return pitch < 42 ? 0 : pitch < 52 ? 1 : 2;
    }

    /** How many octaves of a key this instrument reaches, at least one. */
    public int octaves(int key) {
        return drums() ? 1 : Math.max(1, (highest - lowestRoot(key)) / 12);
    }

    public int clampOctave(int octave, int key) {
        return Math.max(0, Math.min(octaves(key) - 1, octave));
    }

    /**
     * The pitch of a note key.
     *
     * @param pad    0 to 7
     * @param key    the root, 0 (C) to 11 (B)
     * @param octave 0 is the lowest octave it reaches
     */
    public int pitch(int pad, Scale scale, int key, int octave) {
        if (drums()) {
            return DRUM_PADS[Math.floorMod(pad, DRUM_PADS.length)];
        }
        return fold(lowestRoot(key) + 12 * clampOctave(octave, key) + scale.step(pad));
    }

    /** Moves a pitch by whole octaves until this instrument reaches it, so a part written for another voice still fits. */
    public int fold(int pitch) {
        int folded = pitch;
        while (folded > highest) {
            folded -= 12;
        }
        while (folded < lowest) {
            folded += 12;
        }
        return Math.max(lowest, Math.min(highest, folded));
    }

    public boolean reaches(int pitch) {
        return pitch >= lowest && pitch <= highest;
    }

    private int lowestRoot(int key) {
        return lowest + Math.floorMod(key - lowest, 12);
    }
}
