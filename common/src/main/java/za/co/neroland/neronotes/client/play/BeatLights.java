package za.co.neroland.neronotes.client.play;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import za.co.neroland.neronotes.block.BeatLightBlock;
import za.co.neroland.neronotes.block.entity.BeatLightBlockEntity;
import za.co.neroland.neronotes.config.NeroNotesConfig;

/**
 * Flashes the lamps around the player in time with what this player hears. A lamp comes on at most three times a
 * second; with reduced effects it shines steadily while the stage plays.
 */
public final class BeatLights {

    /** Lamps that flash at once; the nearest win. */
    private static final int MOST = 32;
    private static final int STAGE_RANGE = 32;
    private static final int SEE_RANGE = 64;
    private static final long SPACING_NANOS = 334_000_000L;
    private static final long ON_NANOS = 130_000_000L;

    private BeatLights() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || BeatLightBlockEntity.seen().isEmpty() || minecraft.isPaused()) {
            return;
        }
        BlockPos eye = minecraft.player.blockPosition();
        List<BeatLightBlockEntity> lamps = new ArrayList<>(BeatLightBlockEntity.seen());
        lamps.removeIf(lamp -> lamp.getLevel() != level || lamp.isRemoved());
        if (lamps.size() > MOST) {
            lamps.sort(Comparator.comparingDouble(lamp -> lamp.getBlockPos().distSqr(eye)));
        }
        long now = System.nanoTime();
        boolean steady = NeroNotesConfig.REDUCED_EFFECTS.get();
        for (int i = 0; i < lamps.size(); i++) {
            BeatLightBlockEntity lamp = lamps.get(i);
            BlockPos pos = lamp.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!state.hasProperty(BeatLightBlock.LIT)) {
                continue;
            }
            boolean close = i < MOST && pos.distSqr(eye) <= SEE_RANGE * SEE_RANGE;
            boolean on = close && on(lamp, stage(pos), state.getValue(BeatLightBlock.FOLLOW), now, steady);
            if (on != state.getValue(BeatLightBlock.LIT)) {
                level.setBlock(pos, state.setValue(BeatLightBlock.LIT, on), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static boolean on(BeatLightBlockEntity lamp, @Nullable StageView stage, int follow, long now, boolean steady) {
        if (stage == null || !stage.playing()) {
            return false;
        }
        if (steady) {
            return true;
        }
        long flash = stage.flash(follow);
        if (flash != lamp.shown && now - flash < ON_NANOS && (lamp.since == Long.MIN_VALUE || now - lamp.since >= SPACING_NANOS)) {
            lamp.shown = flash;
            lamp.since = now;
        }
        return lamp.since != Long.MIN_VALUE && now - lamp.since < ON_NANOS;
    }

    private static @Nullable StageView stage(BlockPos pos) {
        StageView nearest = null;
        double best = STAGE_RANGE * STAGE_RANGE;
        for (StageView view : StageClient.all()) {
            double distance = view.state().stage().distSqr(pos);
            if (distance <= best) {
                best = distance;
                nearest = view;
            }
        }
        return nearest;
    }
}
