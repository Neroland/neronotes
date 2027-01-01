package za.co.neroland.neronotes.band;

/** What a stage plays. The order is saved and sent: append only. */
public enum StageMode {
    SONG,
    JAM;

    public static StageMode byOrdinal(int ordinal) {
        return ordinal == JAM.ordinal() ? JAM : SONG;
    }
}
