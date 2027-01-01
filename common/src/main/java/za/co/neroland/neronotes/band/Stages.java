package za.co.neroland.neronotes.band;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.neronotes.block.entity.StageDeskBlockEntity;
import za.co.neroland.neronotes.network.JamNotePayload;
import za.co.neroland.neronotes.network.PlayHitPayload;

/**
 * The stages that are in use and who plays on them. Everything here is memory only: a band ends with the server,
 * and nobody's play is ever written down.
 */
public final class Stages {

    private static final Set<Stage> LIVE = new LinkedHashSet<>();
    private static final Map<UUID, Stage> BANDS = new HashMap<>();

    private static final Set<StageDeskBlockEntity> DESKS = new LinkedHashSet<>();

    private Stages() {
    }

    /** A desk came into the world, or its chunk did. */
    public static void loaded(StageDeskBlockEntity desk) {
        DESKS.add(desk);
    }

    public static void unloaded(StageDeskBlockEntity desk) {
        DESKS.remove(desk);
    }

    /** The loaded desks of one player. */
    public static List<StageDeskBlockEntity> ownedBy(UUID player) {
        return DESKS.stream().filter(desk -> desk.owns(player)).toList();
    }

    /** The nearest loaded desk within {@code range} blocks. */
    public static @Nullable StageDeskBlockEntity desk(ServerLevel level, BlockPos pos, int range) {
        StageDeskBlockEntity nearest = null;
        double best = (double) range * range;
        for (StageDeskBlockEntity desk : DESKS) {
            double distance = desk.getBlockPos().distSqr(pos);
            if (desk.getLevel() == level && distance <= best) {
                best = distance;
                nearest = desk;
            }
        }
        return nearest;
    }

    static void add(Stage stage) {
        LIVE.add(stage);
    }

    static void remove(Stage stage) {
        LIVE.remove(stage);
    }

    static void joined(UUID player, Stage stage) {
        BANDS.put(player, stage);
    }

    static void left(UUID player) {
        BANDS.remove(player);
    }

    /** The stage a player is in the band of. */
    public static @Nullable Stage of(UUID player) {
        return BANDS.get(player);
    }

    public static List<Stage> live() {
        return List.copyOf(LIVE);
    }

    /** The nearest stage in use within {@code range} blocks. */
    public static @Nullable Stage near(ServerLevel level, BlockPos pos, int range) {
        Stage nearest = null;
        double best = (double) range * range;
        for (Stage stage : LIVE) {
            double distance = stage.pos().distSqr(pos);
            if (stage.level() == level && distance <= best) {
                best = distance;
                nearest = stage;
            }
        }
        return nearest;
    }

    public static void onHit(PlayHitPayload payload, ServerPlayer player) {
        Stage stage = of(player.getUUID());
        if (stage != null && stage.pos().equals(payload.stage())) {
            stage.hit(player, payload.song(), payload.gem(), payload.offset());
        }
    }

    public static void onJamNote(JamNotePayload payload, ServerPlayer player) {
        Stage stage = of(player.getUUID());
        if (stage != null && stage.pos().equals(payload.stage())) {
            stage.jam(player, payload.pitch(), payload.ms());
        }
    }

    /** The nearest stage that invited this player and waits for an answer. */
    public static @Nullable Stage inviting(ServerPlayer player) {
        Stage nearest = null;
        for (Stage stage : LIVE) {
            if (stage.level() == player.level() && stage.invited(player.getUUID()) && (nearest == null
                    || stage.pos().distSqr(player.blockPosition()) < nearest.pos().distSqr(player.blockPosition()))) {
                nearest = stage;
            }
        }
        return nearest;
    }

    /** A player left the server, or asked for their data to be erased. */
    public static void forget(UUID player) {
        for (Stage stage : live()) {
            stage.forget(player);
        }
        BANDS.remove(player);
    }

    public static void clear() {
        LIVE.clear();
        BANDS.clear();
        DESKS.clear();
    }
}
