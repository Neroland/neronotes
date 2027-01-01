package za.co.neroland.neronotes.network;

import java.util.Objects;

import za.co.neroland.neronotes.instrument.Instrument;

/**
 * Where everything about instruments and bands lands on a client. The client installs its own; on a dedicated server and
 * before that, nothing happens. Common code never touches a client class.
 */
public final class BandClientHandlers {

    /** What the client does with it. Called on the client's main thread. */
    public interface Client {

        /** The local player used an instrument: start or stop playing it. */
        void use(Instrument instrument);

        void performerNote(PerformerNotePayload payload);

        /** How a stage stands. */
        void stage(StageStatePayload payload);

        void score(StageScorePayload payload);

        void hit(StageHitPayload payload);

        void echo(JamEchoPayload payload);

        void deskPlayers(DeskPlayersPayload payload);
    }

    private static final Client NONE = new Client() {
        @Override
        public void use(Instrument instrument) {
            // No client here.
        }

        @Override
        public void performerNote(PerformerNotePayload payload) {
            // No client here.
        }

        @Override
        public void stage(StageStatePayload payload) {
            // No client here.
        }

        @Override
        public void score(StageScorePayload payload) {
            // No client here.
        }

        @Override
        public void hit(StageHitPayload payload) {
            // No client here.
        }

        @Override
        public void echo(JamEchoPayload payload) {
            // No client here.
        }

        @Override
        public void deskPlayers(DeskPlayersPayload payload) {
            // No client here.
        }
    };

    private static volatile Client client = NONE;

    private BandClientHandlers() {
    }

    public static void install(Client installed) {
        client = Objects.requireNonNull(installed, "client");
    }

    public static Client client() {
        return client;
    }
}
