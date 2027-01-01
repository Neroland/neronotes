package za.co.neroland.neronotes.band;

/** A stage as its owner sees it from afar: numbers and a song title, never a place or a player. */
public record StageSummary(String id, boolean own, StageMode mode, StagePhase phase, boolean open, boolean concert,
                           int songs, int players, String title, int applause, long tips) {
}
