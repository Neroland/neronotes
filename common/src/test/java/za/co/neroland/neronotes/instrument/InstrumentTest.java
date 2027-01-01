package za.co.neroland.neronotes.instrument;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import za.co.neroland.neronotes.voice.VoiceDefinition;
import za.co.neroland.neronotes.voice.VoiceFamily;
import za.co.neroland.neronotes.voice.VoiceRegistry;

class InstrumentTest {

    @Test
    void everyVoiceFamilyHasOneInstrumentWithTheBandOfItsVoice() {
        VoiceRegistry.bootstrap();
        Set<VoiceFamily> families = new HashSet<>();
        for (Instrument instrument : Instrument.values()) {
            assertTrue(families.add(instrument.family()), instrument.id());
            VoiceDefinition voice = VoiceRegistry.shared().resolve(instrument.voiceId());
            assertEquals(instrument.voiceId(), voice.voiceId());
            assertEquals(instrument.family(), voice.family());
            assertEquals(voice.minPitch(), instrument.lowest(), instrument.id());
            assertEquals(voice.maxPitch(), instrument.highest(), instrument.id());
        }
        assertEquals(VoiceFamily.values().length, families.size());
    }

    @Test
    void everyKeyPlaysANoteOfTheScaleTheInstrumentReaches() {
        for (Instrument instrument : Instrument.values()) {
            for (Scale scale : Scale.values()) {
                Set<Integer> inScale = new HashSet<>();
                for (int pad = 0; pad < Scale.NOTES; pad++) {
                    inScale.add(scale.step(pad) % 12);
                }
                for (int key = 0; key < Keys.COUNT; key++) {
                    for (int octave = -1; octave <= instrument.octaves(key); octave++) {
                        for (int pad = 0; pad < Scale.NOTES; pad++) {
                            int pitch = instrument.pitch(pad, scale, key, octave);
                            assertTrue(instrument.reaches(pitch), instrument + " " + pitch);
                            if (!instrument.drums()) {
                                assertTrue(inScale.contains(Math.floorMod(pitch - key, 12)));
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void aMajorScaleClimbsToTheOctave() {
        Instrument keytar = Instrument.PULSE_KEYTAR;
        assertEquals(72, keytar.pitch(0, Scale.MAJOR, 0, 1));
        assertEquals(84, keytar.pitch(7, Scale.MAJOR, 0, 1));
        assertEquals(3, keytar.octaves(0));
        assertEquals("F#", Keys.name(66));
    }

    @Test
    void foldingMovesByOctavesOnly() {
        for (Instrument instrument : Instrument.values()) {
            for (int pitch = 0; pitch <= 127; pitch++) {
                int folded = instrument.fold(pitch);
                assertTrue(instrument.reaches(folded));
                assertEquals(0, Math.floorMod(folded - pitch, 12));
            }
        }
    }

    @Test
    void scalesFitTheKeyOfTheBand() {
        for (Scale scale : Scale.values()) {
            assertTrue(scale.fitting(true).minor());
            assertFalse(scale.fitting(false).minor());
            assertTrue(scale.next(true).minor());
        }
    }

    @Test
    void theLimiterAllowsARollAndThenTwentyNotesASecond() {
        NoteLimiter limiter = new NoteLimiter();
        UUID player = new UUID(1, 2);
        int taken = 0;
        for (int i = 0; i < 100; i++) {
            taken += limiter.take(player, 50) ? 1 : 0;
        }
        assertEquals(16, taken);
        taken = 0;
        for (int tick = 51; tick <= 150; tick++) {
            for (int i = 0; i < 5; i++) {
                taken += limiter.take(player, tick) ? 1 : 0;
            }
        }
        assertEquals(100, taken);
        limiter.forget(player);
        assertEquals(0, limiter.size());
    }
}
