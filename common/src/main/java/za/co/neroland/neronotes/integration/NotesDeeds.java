package za.co.neroland.neronotes.integration;

import java.util.List;
import java.util.UUID;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.deed.Deed;
import za.co.neroland.nerolandcore.deed.Deeds;

import za.co.neroland.neronotes.NeroNotesCommon;

/**
 * What NeroNotes tells Neroland Core's deeds each time a player does it, so that another mod (NeroTrophies' Trophy
 * Seasons) can count it. Nothing is stored here and no player is logged. The ids are a public contract: never rename one.
 */
public final class NotesDeeds {

    /** Played in a concert from a set list until its last song was over. */
    public static final Identifier CONCERT_GIVEN = id("concert_given");

    public static final List<Identifier> ALL = List.of(CONCERT_GIVEN);

    private NotesDeeds() {
    }

    /** {@code player} did {@code deed} once. */
    public static void report(MinecraftServer server, UUID player, Identifier deed) {
        Deeds.report(server, player, deed, 1, Deed.UNTIMED);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, path);
    }
}
