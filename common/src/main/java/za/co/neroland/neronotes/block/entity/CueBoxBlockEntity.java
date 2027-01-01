package za.co.neroland.neronotes.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import za.co.neroland.neronotes.band.Cue;
import za.co.neroland.neronotes.band.Stage;
import za.co.neroland.neronotes.band.StageMode;
import za.co.neroland.neronotes.band.StagePhase;
import za.co.neroland.neronotes.band.Stages;
import za.co.neroland.neronotes.block.CueBoxBlock;

/** What the box waits for. It follows the nearest stage that plays, on the time its audience hears. */
public class CueBoxBlockEntity extends BlockEntity {

    public static final int RANGE = 32;
    private static final int ON_TICKS = 2;
    /** From one signal to the next, so that a redstone circuit can tell them apart. */
    private static final int SPACING_TICKS = 4;

    private Cue cue = Cue.BEAT;
    private int bar = 1;
    private StagePhase phase = StagePhase.IDLE;
    private double heard = Double.NEGATIVE_INFINITY;
    private int sinceOn = SPACING_TICKS;

    public CueBoxBlockEntity(BlockPos pos, BlockState state) {
        super(NeroNotesBlockEntities.CUE_BOX.get(), pos, state);
    }

    public Cue cue() {
        return cue;
    }

    public int bar() {
        return bar;
    }

    public void set(Cue cue, int bar) {
        this.cue = cue;
        this.bar = Math.max(1, Math.min(Cue.LAST_BAR, bar));
        setChanged();
    }

    public void serverTick(ServerLevel level, BlockState state) {
        sinceOn = Math.min(sinceOn + 1, 1000);
        boolean due = due(Stages.near(level, worldPosition, RANGE));
        boolean on = state.getValue(CueBoxBlock.POWERED);
        if (due && sinceOn >= SPACING_TICKS) {
            sinceOn = 0;
            if (!on) {
                power(level, state, true);
            }
        } else if (on && sinceOn >= ON_TICKS) {
            power(level, state, false);
        }
    }

    private void power(ServerLevel level, BlockState state, boolean on) {
        level.setBlock(worldPosition, state.setValue(CueBoxBlock.POWERED, on), Block.UPDATE_ALL);
    }

    private boolean due(@Nullable Stage stage) {
        StagePhase before = phase;
        phase = stage == null ? StagePhase.IDLE : stage.phase();
        if (stage == null || phase != StagePhase.PLAYING) {
            heard = Double.NEGATIVE_INFINITY;
            return cue == Cue.END && before == StagePhase.PLAYING && phase == StagePhase.BREAK;
        }
        boolean jam = stage.mode() == StageMode.JAM;
        double beat = jam ? stage.jamClock().beat() : stage.song() == null ? 0 : stage.song().beatMs();
        double now = stage.position() - (jam ? 0 : Stage.LISTENER_DELAY_MS);
        double from = heard;
        heard = now;
        return cue.between(from, now, beat, bar);
    }

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
    //?} else {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput output = ValueOutput.of(tag, registries);
    *///?}
        output.putInt("cue", cue.ordinal());
        output.putInt("bar", bar);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
    //?} else {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput input = ValueInput.of(tag, registries);
    *///?}
        cue = Cue.byOrdinal(input.getIntOr("cue", 0));
        bar = Math.max(1, Math.min(Cue.LAST_BAR, input.getIntOr("bar", 1)));
    }
}
