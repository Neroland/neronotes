package za.co.neroland.neronotes.menu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.neronotes.band.Song;
import za.co.neroland.neronotes.band.Stage;
import za.co.neroland.neronotes.band.StageMode;
import za.co.neroland.neronotes.band.StagePhase;
import za.co.neroland.neronotes.block.entity.StageDeskBlockEntity;
import za.co.neroland.neronotes.item.NeroNotesItems;
import za.co.neroland.neronotes.network.DeskPlayersPayload;
import za.co.neroland.neronotes.platform.Services;

/** The Stage Desk's screen. Every button is a vanilla menu button, and the server checks each press again. */
public class StageDeskMenu extends AbstractContainerMenu {

    public static final int BUTTON_MODE = 0;
    public static final int BUTTON_SLOWER = 1;
    public static final int BUTTON_FASTER = 2;
    public static final int BUTTON_KEY_DOWN = 3;
    public static final int BUTTON_KEY_UP = 4;
    public static final int BUTTON_MINOR = 5;
    public static final int BUTTON_OPEN = 6;
    public static final int BUTTON_PLAY = 7;
    public static final int BUTTON_CONCERT = 8;
    public static final int BUTTON_TIP = 9;
    public static final int BUTTON_JOIN = 10;
    public static final int BUTTON_PART = 11;
    public static final int BUTTON_INVITE = 20;

    public static final int DATA_MODE = 0;
    public static final int DATA_SPEED = 1;
    public static final int DATA_TEMPO = 2;
    public static final int DATA_KEY = 3;
    public static final int DATA_MINOR = 4;
    public static final int DATA_OPEN = 5;
    public static final int DATA_CONCERT = 6;
    public static final int DATA_PHASE = 7;
    public static final int DATA_EDIT = 8;
    public static final int DATA_MEMBER = 9;
    /** The viewer's part from 1, or 0. */
    public static final int DATA_PART = 10;
    /** One bit for each part somebody plays. */
    public static final int DATA_TAKEN = 11;
    /** What a tip costs; 0 when tips are off. */
    public static final int DATA_TIP = 12;
    public static final int DATA_TIP_NOW = 13;
    /** The sum of all tips in two halves of 15 bits, for the owner only. */
    public static final int DATA_TIPS_LOW = 14;
    public static final int DATA_TIPS_HIGH = 15;
    private static final int DATA_COUNT = 16;
    private static final int HALF = 0x7FFF;
    private static final int TIP_TICKS = 10;

    public static final int INVENTORY_Y = 140;
    private static final int LOOK_TICKS = 10;

    private final SimpleContainerData data = new SimpleContainerData(DATA_COUNT);
    private final @Nullable StageDeskBlockEntity desk;
    private final @Nullable ServerPlayer viewer;
    private List<DeskPlayersPayload.Row> rows = List.of();
    private int ticks;
    private int tipped = -TIP_TICKS;

    public StageDeskMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, null, null);
    }

    public StageDeskMenu(int containerId, Inventory inventory, @Nullable StageDeskBlockEntity desk,
                         @Nullable ServerPlayer viewer) {
        super(NeroNotesMenus.STAGE_DESK.get(), containerId);
        this.desk = desk;
        this.viewer = viewer;
        Container disks = desk == null ? new SimpleContainer(StageDeskBlockEntity.DISKS) : desk.disks();
        for (int i = 0; i < StageDeskBlockEntity.DISKS; i++) {
            addSlot(new DiskSlot(disks, i, 9 + i * 20, 20));
        }
        for (int i = 0; i < 36; i++) {
            int x = 8 + i % 9 * 18;
            int y = i < 9 ? INVENTORY_Y + 58 : INVENTORY_Y + (i / 9 - 1) * 18;
            //? if >=26.4 {
            addSlot(new Slot(inventory, i, x, y, i < 9 ? Slot.Section.HOTBAR : Slot.Section.INVENTORY));
            //?} else {
            /*addSlot(new Slot(inventory, i, x, y));
            *///?}
        }
        addDataSlots(data);
        refresh();
    }

    /** Takes one custom disk, and only from those who may change the set list. */
    private final class DiskSlot extends Slot {
        private DiskSlot(Container container, int index, int x, int y) {
            //? if >=26.4 {
            super(container, index, x, y, Section.INPUT);
            //?} else {
            /*super(container, index, x, y);
            *///?}
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return value(DATA_EDIT) != 0 && stack.is(NeroNotesItems.CUSTOM_DISK.get());
        }

        @Override
        public boolean mayPickup(Player player) {
            return value(DATA_EDIT) != 0;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    public int value(int index) {
        return data.get(index);
    }

    /** All tips so far, as far as this viewer may see them. */
    public int tips() {
        return value(DATA_TIPS_LOW) | value(DATA_TIPS_HIGH) << 15;
    }

    private void refresh() {
        if (desk == null || viewer == null) {
            return;
        }
        Stage stage = desk.running();
        int part = stage == null ? -1 : stage.part(viewer.getUUID());
        int taken = 0;
        for (int i = 0; stage != null && i < Song.PARTS; i++) {
            taken |= stage.taken(i) ? 1 << i : 0;
        }
        data.set(DATA_MODE, desk.mode().ordinal());
        data.set(DATA_SPEED, desk.speed());
        data.set(DATA_TEMPO, desk.tempo());
        data.set(DATA_KEY, desk.key());
        data.set(DATA_MINOR, desk.minor() ? 1 : 0);
        data.set(DATA_OPEN, desk.open() ? 1 : 0);
        data.set(DATA_CONCERT, desk.concert() ? 1 : 0);
        data.set(DATA_PHASE, stage == null ? 0 : stage.phase().ordinal());
        data.set(DATA_EDIT, desk.mayEdit(viewer) ? 1 : 0);
        data.set(DATA_MEMBER, stage != null && stage.has(viewer.getUUID()) ? 1 : 0);
        data.set(DATA_PART, part + 1);
        data.set(DATA_TAKEN, taken);
        data.set(DATA_TIP, Stage.tipAmount());
        data.set(DATA_TIP_NOW, stage != null && stage.concert() && !stage.has(viewer.getUUID()) ? 1 : 0);
        int tips = desk.mayEdit(viewer) ? (int) Math.min(desk.tips(), HALF << 15 | HALF) : 0;
        data.set(DATA_TIPS_LOW, tips & HALF);
        data.set(DATA_TIPS_HIGH, tips >> 15);
    }

    @Override
    public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
        if (desk != null && viewer != null && ticks++ % LOOK_TICKS == 0) {
            List<DeskPlayersPayload.Row> now = near(desk, viewer);
            if (!now.equals(rows) || ticks == 1) {
                rows = now;
                Services.network().sendToPlayer(viewer, new DeskPlayersPayload(containerId, now));
            }
        }
    }

    private static List<DeskPlayersPayload.Row> near(StageDeskBlockEntity desk, ServerPlayer viewer) {
        Vec3 centre = Vec3.atCenterOf(desk.getBlockPos());
        Stage stage = desk.running();
        List<ServerPlayer> players = new ArrayList<>(((ServerLevel) desk.getLevel()).players());
        players.removeIf(player -> player == viewer || player.isSpectator()
                || player.distanceToSqr(centre) > Stage.REACH * Stage.REACH);
        players.sort(Comparator.comparingInt(ServerPlayer::getId));
        List<DeskPlayersPayload.Row> rows = new ArrayList<>();
        for (ServerPlayer player : players.subList(0, Math.min(players.size(), DeskPlayersPayload.MOST))) {
            int state = stage == null ? 0 : stage.has(player.getUUID()) ? 2 : stage.invited(player.getUUID()) ? 1 : 0;
            rows.add(new DeskPlayersPayload.Row(player.getId(), state));
        }
        return rows;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (desk == null || viewer == null || player != viewer || !stillValid(player)) {
            return false;
        }
        boolean edit = desk.mayEdit(viewer);
        boolean member = desk.running() != null && desk.running().has(viewer.getUUID());
        String refused = null;
        if (id == BUTTON_JOIN) {
            if (member) {
                desk.stage().leave(viewer.getUUID());
            } else {
                refused = desk.stage().join(viewer);
            }
        } else if (id == BUTTON_TIP) {
            if (desk.running() != null && ticks - tipped >= TIP_TICKS) {
                tipped = ticks;
                refused = desk.running().tip(viewer);
            }
        } else if (id >= BUTTON_PART && id < BUTTON_PART + Song.PARTS) {
            refused = desk.stage().take(viewer, id - BUTTON_PART);
        } else if (id == BUTTON_PLAY) {
            if (!edit && !(member && desk.open())) {
                refused = "neronotes.stage.not_yours";
            } else if (desk.running() != null && desk.running().phase() != StagePhase.IDLE) {
                desk.running().stop();
            } else {
                refused = desk.stage().start();
            }
        } else if (!edit) {
            refused = "neronotes.stage.not_yours";
        } else if (id >= BUTTON_INVITE && id < BUTTON_INVITE + rows.size()) {
            if (viewer.level().getEntity(rows.get(id - BUTTON_INVITE).entityId()) instanceof ServerPlayer guest) {
                desk.stage().invite(guest);
            }
        } else {
            switch (id) {
                case BUTTON_MODE -> desk.mode(desk.mode() == StageMode.SONG ? StageMode.JAM : StageMode.SONG);
                case BUTTON_SLOWER -> desk.faster(-1);
                case BUTTON_FASTER -> desk.faster(1);
                case BUTTON_KEY_DOWN -> desk.key(desk.key() - 1);
                case BUTTON_KEY_UP -> desk.key(desk.key() + 1);
                case BUTTON_MINOR -> desk.minor(!desk.minor());
                case BUTTON_OPEN -> desk.open(!desk.open());
                case BUTTON_CONCERT -> desk.concert(!desk.concert());
                default -> {
                    return false;
                }
            }
        }
        if (refused != null) {
            viewer.sendSystemMessage(Component.translatable(refused));
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < StageDeskBlockEntity.DISKS
                ? moveItemStackTo(stack, StageDeskBlockEntity.DISKS, slots.size(), true)
                : moveItemStackTo(stack, 0, StageDeskBlockEntity.DISKS, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return desk == null || !desk.isRemoved()
                && player.distanceToSqr(Vec3.atCenterOf(desk.getBlockPos())) <= 64;
    }
}
