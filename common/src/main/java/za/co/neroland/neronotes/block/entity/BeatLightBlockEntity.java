package za.co.neroland.neronotes.block.entity;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Saves nothing. It is there so that a client knows the lamps around it without searching for them. */
public class BeatLightBlockEntity extends BlockEntity {

    /** Only ever holds the lamps of the client's own world. */
    private static final Set<BeatLightBlockEntity> SEEN = new LinkedHashSet<>();

    /** The client's: when it last came on, by the nano clock. */
    public long since = Long.MIN_VALUE;
    /** The client's: the flash it showed last. */
    public long shown;

    public BeatLightBlockEntity(BlockPos pos, BlockState state) {
        super(NeroNotesBlockEntities.BEAT_LIGHT.get(), pos, state);
    }

    public static Collection<BeatLightBlockEntity> seen() {
        return Collections.unmodifiableCollection(SEEN);
    }

    public static void forgetAll() {
        SEEN.clear();
    }

    private void note() {
        if (level != null && level.isClientSide()) {
            SEEN.add(this);
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        note();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        note();
    }

    /** Runs on chunk unload too, so it must not touch the world. */
    @Override
    public void setRemoved() {
        if (level != null && level.isClientSide()) {
            SEEN.remove(this);
        }
        super.setRemoved();
    }
}
