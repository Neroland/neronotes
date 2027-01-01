package za.co.neroland.neronotes.voice;

import java.util.Comparator;
import java.util.List;

import net.minecraft.resources.Identifier;

import za.co.neroland.neronotes.score.Score;

/**
 * One playable voice: id, the {@link net.minecraft.sounds.SoundEvent}
 * <em>identifier</em> it renders through, its pitch band and its
 * {@link VoiceFamily}.
 *
 * <p>Deliberately holds the sound event's {@link Identifier}, not the
 * {@code SoundEvent} itself: definitions stay plain data, usable in plain-JVM
 * tests and on the server without a live registry. Resolution to an actual
 * {@code SoundEvent} happens client-side at play time (Stage 3), which is
 * also what lets a voice pack reference any sound event — ours, vanilla's or
 * another mod's — without code.</p>
 *
 * <p>A voice is played from one or more {@link Sample}s, each a recording of a known note. {@link #play(int)} picks the
 * nearest one and says how far to shift it, so every voice sounds the note it was asked for and all of them are in tune
 * with each other.</p>
 *
 * @param voiceId      stable voice id, e.g. {@code neronotes:void_bass}
 * @param soundEventId the sound event this voice renders through
 * @param family       the voice family
 * @param minPitch     lowest playable pitch (MIDI-style, inclusive)
 * @param maxPitch     highest playable pitch (MIDI-style, inclusive)
 * @param samples      the recordings, lowest root first; never empty
 */
public record VoiceDefinition(String voiceId, Identifier soundEventId, VoiceFamily family,
                              int minPitch, int maxPitch, List<Sample> samples) {

    /** The most samples one voice may list. */
    public static final int MAX_SAMPLES = 32;

    /** One recording: its sound event, and the note it sounds when it is not shifted. */
    public record Sample(Identifier soundEventId, int root) {

        public Sample {
            if (soundEventId == null) {
                throw new IllegalArgumentException("a sample needs a sound event");
            }
            if (root < Score.MIN_PITCH || root > Score.MAX_PITCH) {
                throw new IllegalArgumentException("sample root " + root + " is not a note");
            }
        }
    }

    /** What to play for one note: the sound, and Minecraft's pitch multiplier for it (0.5 to 2). */
    public record Played(Identifier soundEventId, float multiplier) {
    }

    /** A voice of one recording whose root nobody named: it is taken to sound the middle of the band. */
    public VoiceDefinition(String voiceId, Identifier soundEventId, VoiceFamily family, int minPitch, int maxPitch) {
        this(voiceId, soundEventId, family, minPitch, maxPitch, List.of());
    }

    public VoiceDefinition {
        if (voiceId == null || voiceId.isBlank()) {
            throw new IllegalArgumentException("voiceId must not be blank");
        }
        if (soundEventId == null) {
            throw new IllegalArgumentException("soundEventId must not be null");
        }
        if (family == null) {
            throw new IllegalArgumentException("family must not be null");
        }
        if (minPitch < Score.MIN_PITCH || maxPitch > Score.MAX_PITCH || minPitch > maxPitch) {
            throw new IllegalArgumentException("pitch band [" + minPitch + ", " + maxPitch
                    + "] must lie within [" + Score.MIN_PITCH + ", " + Score.MAX_PITCH + "] with min <= max");
        }
        if (samples == null || samples.isEmpty()) {
            samples = List.of(new Sample(soundEventId, (minPitch + maxPitch) / 2));
        } else if (samples.size() > MAX_SAMPLES) {
            throw new IllegalArgumentException("more than " + MAX_SAMPLES + " samples");
        } else {
            samples = samples.stream().sorted(Comparator.comparingInt(Sample::root)).toList();
        }
    }

    /** Whether a score pitch lies inside this voice's band. */
    public boolean inBand(int pitch) {
        return pitch >= minPitch && pitch <= maxPitch;
    }

    /** The nearest playable pitch: {@code pitch} clamped into the band. */
    public int clampToBand(int pitch) {
        return Math.max(minPitch, Math.min(maxPitch, pitch));
    }

    /**
     * The sound for a score pitch: the sample with the nearest root, shifted by equal temperament. Minecraft can shift a
     * sound by an octave each way; a note further off is moved by whole octaves, so it stays the same note of the scale.
     */
    public Played play(int pitch) {
        int note = clampToBand(pitch);
        Sample nearest = samples.get(0);
        for (Sample sample : samples) {
            if (Math.abs(sample.root() - note) < Math.abs(nearest.root() - note)) {
                nearest = sample;
            }
        }
        int shift = note - nearest.root();
        while (shift > 12) {
            shift -= 12;
        }
        while (shift < -12) {
            shift += 12;
        }
        return new Played(nearest.soundEventId(), (float) Math.pow(2.0, shift / 12.0));
    }
}
