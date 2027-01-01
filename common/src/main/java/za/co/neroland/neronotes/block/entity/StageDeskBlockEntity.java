package za.co.neroland.neronotes.block.entity;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.neronotes.band.StageSummary;
import za.co.neroland.neronotes.band.StagePhase;
import za.co.neroland.neronotes.band.JamClock;
import za.co.neroland.neronotes.band.Song;
import za.co.neroland.neronotes.band.Stage;
import za.co.neroland.neronotes.band.StageMode;
import za.co.neroland.neronotes.band.StageStore;
import za.co.neroland.neronotes.band.Stages;
import za.co.neroland.neronotes.block.StageDeskBlock;
import za.co.neroland.neronotes.item.CustomDiskItem;
import za.co.neroland.neronotes.item.DiskContents;
import za.co.neroland.neronotes.signal.ChannelAccess;

/**
 * A Stage Desk: its set list and settings, and the {@link Stage} while somebody uses it. Saved here is only what
 * belongs to the block; the owner is in {@link StageStore} under the desk's own id.
 */
public class StageDeskBlockEntity extends BlockEntity {

    /** How many disks a set list holds. */
    public static final int DISKS = 5;

    private final SimpleContainer disks = new SimpleContainer(DISKS) {
        @Override
        public void setChanged() {
            super.setChanged();
            StageDeskBlockEntity.this.setChanged();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    };
    private UUID deskId = UUID.randomUUID();
    private StageMode mode = StageMode.SONG;
    private int speed = 100;
    private int tempo = JamClock.USUAL;
    private int key;
    private boolean minor;
    private boolean open = true;
    private boolean concert;
    /** All tips ever given here, as one sum: never who gave them. */
    private long tips;
    private @Nullable Stage stage;

    public StageDeskBlockEntity(BlockPos pos, BlockState state) {
        super(NeroNotesBlockEntities.STAGE_DESK.get(), pos, state);
    }

    // ------------------------------------------------------------------ owner

    /** A desk nobody owns belongs to whoever places or opens it. */
    public void claim(ServerPlayer player) {
        StageStore store = StageStore.get(player.level().getServer());
        if (store.owner(deskId) == null) {
            store.own(deskId, player.getUUID());
        }
    }

    public boolean owns(UUID player) {
        return level instanceof ServerLevel server && player.equals(StageStore.get(server.getServer()).owner(deskId));
    }

    /** Whether a player may change the settings and the disks. */
    public boolean mayEdit(ServerPlayer player) {
        return owns(player.getUUID()) || ChannelAccess.isOperator(player);
    }

    // ------------------------------------------------------------------ settings

    public Container disks() {
        return disks;
    }

    public @Nullable DiskContents disk(int slot) {
        ItemStack stack = disks.getItem(slot);
        return stack.isEmpty() ? null : CustomDiskItem.contentsOf(stack);
    }

    public StageMode mode() {
        return mode;
    }

    public int speed() {
        return speed;
    }

    public int tempo() {
        return tempo;
    }

    public int key() {
        return key;
    }

    public boolean minor() {
        return minor;
    }

    /** Whether anybody may join, not only invited players. */
    public boolean open() {
        return open;
    }

    public boolean concert() {
        return concert;
    }

    public void mode(StageMode value) {
        mode = value;
        settingsChanged();
    }

    /** One step faster or slower: the songs' speed in Song mode, the beat in Jam mode. */
    public void faster(int steps) {
        if (mode == StageMode.JAM) {
            tempo = clamp(tempo + steps * JamClock.STEP, JamClock.SLOWEST, JamClock.FASTEST);
        } else {
            speed = clamp(speed + steps * Song.SPEED_STEP, Song.SLOWEST, Song.FASTEST);
        }
        settingsChanged();
    }

    public void key(int value) {
        key = Math.floorMod(value, 12);
        settingsChanged();
    }

    public void minor(boolean value) {
        minor = value;
        settingsChanged();
    }

    public void open(boolean value) {
        open = value;
        settingsChanged();
    }

    public void concert(boolean value) {
        concert = value;
        settingsChanged();
    }

    public long tips() {
        return tips;
    }

    public void tipped(int amount) {
        if (amount > 0) {
            tips += amount;
            setChanged();
        }
    }

    private void settingsChanged() {
        setChanged();
        if (stage != null) {
            stage.settings();
        }
    }

    private static int clamp(int value, int least, int most) {
        return Math.max(least, Math.min(most, value));
    }

    // ------------------------------------------------------------------ the stage

    /** The stage, started up if nobody used it yet. Server only. */
    public Stage stage() {
        if (stage == null) {
            stage = new Stage((ServerLevel) level, worldPosition, this);
        }
        return stage;
    }

    public @Nullable Stage running() {
        return stage;
    }

    /** What the companion app may show of this stage. The id says nothing about where it stands. */
    public StageSummary view(boolean own) {
        int songs = 0;
        for (int slot = 0; slot < DISKS; slot++) {
            songs += disk(slot) == null ? 0 : 1;
        }
        boolean live = stage != null && stage.phase() != StagePhase.IDLE;
        return new StageSummary(UUID.nameUUIDFromBytes(("stage:" + deskId).getBytes(StandardCharsets.UTF_8)).toString(),
                own, mode, live ? stage.phase() : StagePhase.IDLE, open, concert, songs, stage == null ? 0 : stage.players(),
                live ? stage.title() : "", live ? stage.applause().percent() : 0, tips);
    }

    public void serverTick(ServerLevel server, BlockState state) {
        if (stage != null) {
            stage.tick();
            if (stage.idle()) {
                stage.close();
                stage = null;
            }
        } else if (state.getValue(StageDeskBlock.PLAYING)) {
            playing(false); // the chunk was saved in the middle of a song
        }
    }

    /** Shows on the block whether something is playing. */
    public void playing(boolean playing) {
        if (level != null && getBlockState().getValue(StageDeskBlock.PLAYING) != playing) {
            level.setBlock(worldPosition, getBlockState().setValue(StageDeskBlock.PLAYING, playing), Block.UPDATE_ALL);
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel) {
            Stages.loaded(this);
        }
    }

    /** Runs on chunk unload too, so it must not touch the world. */
    @Override
    public void setRemoved() {
        Stages.unloaded(this);
        if (stage != null) {
            stage.close();
            stage = null;
        }
        super.setRemoved();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level instanceof ServerLevel) {
            Stages.loaded(this);
        }
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
    //?} else {
    /*// Before 1.21.5 there is no such hook on block entities; the block's onRemove calls this instead.
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    *///?}
        if (level instanceof ServerLevel server) {
            net.minecraft.world.Containers.dropContents(server, pos, disks);
            StageStore.get(server.getServer()).remove(deskId);
        }
    }

    // ------------------------------------------------------------------ saving

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items());
    //?} else {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput output = ValueOutput.of(tag, registries);
        ContainerHelper.saveAllItems(output.tag(), items(), output.registries());
    *///?}
        output.store("desk", UUIDUtil.CODEC, deskId);
        output.putInt("mode", mode.ordinal());
        output.putInt("speed", speed);
        output.putInt("tempo", tempo);
        output.putInt("key", key);
        output.putBoolean("minor", minor);
        output.putBoolean("open", open);
        output.putBoolean("concert", concert);
        output.putLong("tips", tips);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        NonNullList<ItemStack> items = NonNullList.withSize(DISKS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    //?} else {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput input = ValueInput.of(tag, registries);
        NonNullList<ItemStack> items = NonNullList.withSize(DISKS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input.tag(), items, input.registries());
    *///?}
        for (int i = 0; i < DISKS; i++) {
            disks.setItem(i, items.get(i));
        }
        deskId = input.read("desk", UUIDUtil.CODEC).orElse(deskId);
        mode = StageMode.byOrdinal(input.getIntOr("mode", 0));
        speed = clamp(input.getIntOr("speed", 100), Song.SLOWEST, Song.FASTEST);
        tempo = clamp(input.getIntOr("tempo", JamClock.USUAL), JamClock.SLOWEST, JamClock.FASTEST);
        key = Math.floorMod(input.getIntOr("key", 0), 12);
        minor = input.getBooleanOr("minor", false);
        open = input.getBooleanOr("open", true);
        concert = input.getBooleanOr("concert", false);
        tips = Math.max(0, input.getLongOr("tips", 0));
    }

    private NonNullList<ItemStack> items() {
        NonNullList<ItemStack> items = NonNullList.withSize(DISKS, ItemStack.EMPTY);
        for (int i = 0; i < DISKS; i++) {
            items.set(i, disks.getItem(i));
        }
        return items;
    }
}
