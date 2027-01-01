package za.co.neroland.neronotes.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neronotes.score.Score;
import za.co.neroland.neronotes.band.Song;
import za.co.neroland.neronotes.score.ScoreCodec;
import za.co.neroland.neronotes.voice.VoiceDefinition;
import za.co.neroland.neronotes.voice.VoiceFamily;
import za.co.neroland.neronotes.voice.VoiceRegistry;

/** The exhibit's music: loops cleanly, fits a disk, and uses only shipped voices inside their bands. */
class DemoScoresTest {

    private static final int DEFAULT_DISK_BUDGET_BYTES = 16384;

    private static VoiceRegistry voices() {
        InputStream in = VoiceRegistry.class.getResourceAsStream(VoiceRegistry.DEFAULT_PACK_RESOURCE);
        assertNotNull(in);
        return VoiceRegistry.parse(new InputStreamReader(in, StandardCharsets.UTF_8), "default.json");
    }

    @Test
    void everyPieceLoopsFitsADiskAndStaysInBand() throws Exception {
        List<Score> scores = new ArrayList<>(List.of(DemoScores.stage()));
        DemoScores.library().forEach(piece -> scores.add(piece.score()));
        VoiceRegistry voices = voices();
        for (Score score : scores) {
            assertTrue(score.hasLoop());
            byte[] bytes = ScoreCodec.toBytes(score, DEFAULT_DISK_BUDGET_BYTES);
            assertEquals(score, ScoreCodec.fromBytes(bytes, ScoreCodec.HARD_BUDGET_CEILING_BYTES));
            for (Score.Layer layer : score.layers()) {
                VoiceDefinition voice = voices.lookup(layer.voiceId()).orElseThrow();
                for (Score.Note note : layer.notes()) {
                    assertTrue(note.tick() < score.loopEndTick());
                    assertTrue(voice.inBand(note.pitch()), layer.voiceId() + " " + note.pitch());
                }
            }
        }
    }

    @Test
    void theDemoSongGivesFourPlayersEnoughToDo() {
        Song song = Song.of(DemoScores.song(), 100);
        assertEquals(4, song.playable());
        assertTrue(song.lengthMs() > 30_000 && song.lengthMs() < 60_000);
        VoiceRegistry voices = voices();
        for (Score.Layer layer : DemoScores.song().layers()) {
            VoiceDefinition voice = voices.lookup(layer.voiceId()).orElseThrow();
            layer.notes().forEach(note -> assertTrue(voice.inBand(note.pitch()), layer.voiceId() + " " + note.pitch()));
        }
    }

    @Test
    void theStagePieceLeavesTheChimesTuned() {
        VoiceRegistry voices = voices();
        for (Score.Layer layer : DemoScores.stage().layers()) {
            assertTrue(voices.lookup(layer.voiceId()).orElseThrow().family() != VoiceFamily.SYNTH_TEXTURE);
        }
    }

    @Test
    void libraryLabelsNameRealFamilies() {
        for (DemoScores.Piece piece : DemoScores.library()) {
            assertTrue(VoiceFamily.byId(piece.familyId()).isPresent(), piece.title());
        }
    }
}
