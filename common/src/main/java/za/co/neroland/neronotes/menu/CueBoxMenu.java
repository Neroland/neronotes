package za.co.neroland.neronotes.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import za.co.neroland.neronotes.band.Cue;
import za.co.neroland.neronotes.block.entity.CueBoxBlockEntity;

/** The Cue Box's settings. Every button is a vanilla menu button, and the server checks each press again. */
public class CueBoxMenu extends AbstractContainerMenu {

    /** The first of four, one for each {@link Cue}. */
    public static final int BUTTON_CUE = 0;
    /** The first of four, one for each of {@link #STEPS}. */
    public static final int BUTTON_BAR = 10;
    private static final int[] STEPS = {-10, -1, 1, 10};

    private static final int DATA_CUE = 0;
    private static final int DATA_BAR = 1;

    private final SimpleContainerData data = new SimpleContainerData(2);
    private final @Nullable CueBoxBlockEntity box;

    public CueBoxMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, null);
    }

    public CueBoxMenu(int containerId, Inventory inventory, @Nullable CueBoxBlockEntity box) {
        super(NeroNotesMenus.CUE_BOX.get(), containerId);
        this.box = box;
        addDataSlots(data);
        refresh();
    }

    public Cue cue() {
        return Cue.byOrdinal(data.get(DATA_CUE));
    }

    public int bar() {
        return data.get(DATA_BAR);
    }

    private void refresh() {
        if (box != null) {
            data.set(DATA_CUE, box.cue().ordinal());
            data.set(DATA_BAR, box.bar());
        }
    }

    @Override
    public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (box == null || !stillValid(player) || !player.mayBuild()) {
            return false;
        }
        if (id >= BUTTON_CUE && id < BUTTON_CUE + Cue.values().length) {
            box.set(Cue.byOrdinal(id - BUTTON_CUE), box.bar());
            return true;
        }
        if (id >= BUTTON_BAR && id < BUTTON_BAR + STEPS.length) {
            box.set(box.cue(), box.bar() + STEPS[id - BUTTON_BAR]);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return box == null || !box.isRemoved() && player.level() == box.getLevel()
                && player.distanceToSqr(box.getBlockPos().getX() + 0.5, box.getBlockPos().getY() + 0.5,
                        box.getBlockPos().getZ() + 0.5) <= 64;
    }
}
