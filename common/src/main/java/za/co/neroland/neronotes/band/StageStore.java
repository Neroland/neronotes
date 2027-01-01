package za.co.neroland.neronotes.band;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;
import za.co.neroland.neronotes.NeroNotesCommon;

/**
 * Who owns which Stage Desk: a desk's own random id and its owner's UUID, and nothing else. The desk itself holds only the
 * id, so an erased owner is gone from every desk at once, also from those in chunks that aren't loaded. A desk without an
 * owner belongs to the next player who opens it.
 */
public final class StageStore extends SavedData {

    /** Stable, non-identifying recovery label. */
    public static final String RECOVERY_NAME = "neronotes:stages";

    private static final Codec<StageStore> CODEC = CompoundTag.CODEC.xmap(StageStore::load, StageStore::save);
    private static final Supplier<StageStore> FACTORY = StageStore::new;

    public static final SavedDataType<StageStore> TYPE = SavedDataCompat.type(
            Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, "stages"), FACTORY, CODEC);

    private final Map<UUID, UUID> owners = new HashMap<>();

    /** The one accessor. Routed through Core's recovery guard; kept with the overworld. */
    public static StageStore get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), TYPE, StageStore::new, RECOVERY_NAME);
    }

    static StageStore load(CompoundTag root) {
        StageStore store = new StageStore();
        for (String desk : NbtKeys.of(root)) {
            try {
                store.owners.put(UUID.fromString(desk), UUID.fromString(NbtKeys.string(root, desk)));
            } catch (IllegalArgumentException malformed) {
                NeroNotesCommon.LOGGER.warn("[NeroNotes] skipping a malformed stage row");
            }
        }
        return store;
    }

    CompoundTag save() {
        CompoundTag root = new CompoundTag();
        owners.forEach((desk, owner) -> root.putString(desk.toString(), owner.toString()));
        return root;
    }

    public @Nullable UUID owner(UUID desk) {
        return owners.get(desk);
    }

    public void own(UUID desk, UUID owner) {
        if (!owner.equals(owners.put(desk, owner))) {
            setDirty();
        }
    }

    /** A desk was broken. */
    public void remove(UUID desk) {
        if (owners.remove(desk) != null) {
            setDirty();
        }
    }

    public int desksOf(UUID player) {
        return (int) owners.values().stream().filter(player::equals).count();
    }

    public boolean hasRow(UUID player) {
        return owners.containsValue(player);
    }

    public boolean purgePlayer(UUID player) {
        boolean changed = owners.values().removeIf(player::equals);
        if (changed) {
            setDirty();
        }
        return changed;
    }

    /** Erases a player and refreshes the recovery copy, which would still hold them otherwise. */
    public void purgePlayerAndBackup(MinecraftServer server, UUID player) {
        if (purgePlayer(player)) {
            SavedDataRecovery.backupNow(server.overworld(), TYPE, this, RECOVERY_NAME);
        }
    }

    /** The two tag reads whose signatures changed between Minecraft lines. */
    private static final class NbtKeys {
        static java.util.Set<String> of(CompoundTag tag) {
            //? if >=1.21.5 {
            return tag.keySet();
            //?} else {
            /*return tag.getAllKeys();
            *///?}
        }

        static String string(CompoundTag tag, String key) {
            //? if >=1.21.5 {
            return tag.getStringOr(key, "");
            //?} else {
            /*return tag.getString(key);
            *///?}
        }
    }
}
