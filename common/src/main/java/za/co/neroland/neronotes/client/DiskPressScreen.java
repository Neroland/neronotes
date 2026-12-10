package za.co.neroland.neronotes.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.neronotes.item.DiskNames;
import za.co.neroland.neronotes.menu.DiskPressMenu;
import za.co.neroland.neronotes.menu.SequencerMenu;
import za.co.neroland.neronotes.network.DiskPressPayload;
import za.co.neroland.neronotes.platform.Services;

/**
 * The Disk Press screen: title entry, the <strong>first-class anonymity
 * choice</strong> (a full-width toggle between "credited as you" and
 * "anonymous" — opt-out of credit is a button, not a buried setting), the
 * blank-disk input and pressed-disk output slots, and the data-slot-backed
 * size-vs-budget gauge. The press itself is a {@code DiskPressPayload}; every
 * decision (name validation, budget, item movement) is the server's.
 */
public class DiskPressScreen extends AbstractContainerScreen<DiskPressMenu> {

    private static final int W = 176;
    private static final int H = 180;

    private static final int INK = 0xFF05080D;
    private static final int PANEL = 0xFF0B0F16;
    private static final int PANEL_EDGE = 0xFF232B36;
    private static final int TROUGH = 0xFF10161F;
    private static final int TITLE = 0xFFD6ECFF;
    private static final int SUBTLE = 0xFF8DA0B4;
    private static final int ACCENT = 0xFFBF40FF; // the Soundforge violet
    private static final int WARN = 0xFFFF2975;

    private EditBox titleBox;
    private NotesButton anonymityButton;
    private boolean anonymous; // default: credited — anonymity is the opt-out

    public DiskPressScreen(DiskPressMenu menu, Inventory playerInventory, Component title) {
        //? if >=26.1 {
        super(menu, playerInventory, title, W, H);
        //?} else {
        /*super(menu, playerInventory, title);
        this.imageWidth = W;
        this.imageHeight = H;
        *///?}
        this.titleLabelX = 8;
        this.titleLabelY = 5;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 89; // below the gauge, above the inventory rows
    }

    @Override
    protected void init() {
        super.init();
        titleBox = new EditBox(font, leftPos + 8, topPos + 18, W - 16, 14,
                Component.translatable("neronotes.press.title_hint"));
        titleBox.setMaxLength(DiskNames.HARD_MAX_LENGTH);
        titleBox.setHint(Component.translatable("neronotes.press.title_hint"));
        addRenderableWidget(titleBox);
        setInitialFocus(titleBox);
        titleBox.setFocused(true);

        anonymityButton = addRenderableWidget(new NotesButton(leftPos + 8, topPos + 38, W - 16, 14,
                Component.translatable("neronotes.press.credited"), ACCENT, b -> toggleAnonymity()));

        addRenderableWidget(new NotesButton(leftPos + 71, topPos + 60, 34, 18,
                Component.translatable("neronotes.press.press"), ACCENT, b -> press()));
    }

    private void toggleAnonymity() {
        anonymous = !anonymous;
        anonymityButton.setMessage(Component.translatable(
                anonymous ? "neronotes.press.anonymous" : "neronotes.press.credited"));
        anonymityButton.setSelected(anonymous);
    }

    private void press() {
        Services.network().sendToServer(new DiskPressPayload(
                menu.containerId, titleBox.getValue(), anonymous));
    }

    /** Let the focused title box swallow typing (incl. the inventory key). */
    //? if >=1.21.9 {
    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    *///?}
        if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        //? if >=1.21.9 {
        boolean consumed = titleBox != null && (titleBox.keyPressed(event) || titleBox.canConsumeInput());
        //?} else {
        /*boolean consumed = titleBox != null && (titleBox.keyPressed(keyCode, scanCode, modifiers) || titleBox.canConsumeInput());
        *///?}
        if (consumed) {
            return true;
        }
        //? if >=1.21.9 {
        return super.keyPressed(event);
        //?} else {
        /*return super.keyPressed(keyCode, scanCode, modifiers);
        *///?}
    }

    //? if >=26.1 {
    @Override
    //? if >=26.4 {
    /*public void extractContents(GuiGraphicsExtractor g) {
        int mouseX = g.mouseX();
        int mouseY = g.mouseY();
        float partialTick = g.partialTicks();
    *///?} else {
    public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
    //?}
        drawPanel(g);
        //? if >=26.4 {
        /*super.extractContents(g);
        *///?} else {
        super.extractContents(g, mouseX, mouseY, partialTick);
        //?}
    //?} else {
    /*@Override
    protected void renderBg(GuiGraphicsExtractor g, float partialTick, int mouseX, int mouseY) {
        drawPanel(g);
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    *///?}
        drawGauge(g);
        gaugeTooltip(g, mouseX, mouseY);
        //? if <26.1 {
        /*// Before 26.1 AbstractContainerScreen.render does not draw the hovered-slot tooltip itself.
        this.renderTooltip(g, mouseX, mouseY);
        *///?}
    }

    private void drawPanel(GuiGraphicsExtractor g) {
        int l = leftPos;
        int t = topPos;
        g.fill(l - 2, t - 2, l + W + 2, t + H + 2, INK);
        g.fill(l, t, l + W, t + H, PANEL);
        g.fill(l, t + 15, l + W, t + 16, PANEL_EDGE);
        // Slot frames (input, output); the press button sits between them.
        drawSlotFrame(g, 49, 61);
        drawSlotFrame(g, 107, 61);
        // Player inventory slot frames.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(g, 8 + col * 18, 98 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(g, 8 + col * 18, 156);
        }
    }

    private void drawSlotFrame(GuiGraphicsExtractor g, int dx, int dy) {
        int x = leftPos + dx;
        int y = topPos + dy;
        g.fill(x - 1, y - 1, x + 17, y + 17, PANEL_EDGE);
        g.fill(x, y, x + 16, y + 16, TROUGH);
    }

    // The size-vs-budget gauge (panel-relative; 6 px tall inside a 1 px frame).
    private static final int GAUGE_X = 8;
    private static final int GAUGE_Y = 82;

    private void drawGauge(GuiGraphicsExtractor g) {
        int x = leftPos + GAUGE_X;
        int y = topPos + GAUGE_Y;
        int w = W - 16;
        g.fill(x - 1, y - 1, x + w + 1, y + 7, INK);
        g.fill(x, y, x + w, y + 6, TROUGH);
        float frac = Math.min(1.0f, menu.sizeUnits() / (float) menu.budgetUnits());
        int fw = Math.round(w * frac);
        if (fw > 0) {
            g.fill(x, y, x + fw, y + 6, frac >= 1.0f ? WARN : ACCENT);
        }
    }

    /**
     * Hovering the size gauge: what it is, the score's size / the press limit in bytes, and the room left (or how
     * far over the press would refuse it). The score cannot change on this screen, so there is no rate line.
     */
    private void gaugeTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int x = leftPos + GAUGE_X;
        int y = topPos + GAUGE_Y;
        int w = W - 16;
        if (mouseX < x - 1 || mouseX > x + w || mouseY < y - 1 || mouseY > y + 6
                //? if >=26.4 {
                /*|| (getHoveredSlot() != null && getHoveredSlot().slot().hasItem())) {
                *///?} else {
                || (hoveredSlot != null && hoveredSlot.hasItem())) {
                //?}
            return;
        }
        List<Component> lines = new ArrayList<>();
        GaugeTooltips.budget(lines, Component.translatable("neronotes.gui.gauge.score_size"),
                (long) menu.sizeUnits() * SequencerMenu.SIZE_UNIT_BYTES,
                (long) menu.budgetUnits() * SequencerMenu.SIZE_UNIT_BYTES, Double.NaN);
        GaugeTooltips.show(g, font, lines, width, mouseX, mouseY);
    }

    //? if >=26.1 {
    @Override
    //? if >=26.4 {
    /*protected void extractLabels(GuiGraphicsExtractor g) {
        int mouseX = g.mouseX();
        int mouseY = g.mouseY();
    *///?} else {
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
    //?}
    //?} else {
    /*@Override
    protected void renderLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
    *///?}
        g.text(font, title, titleLabelX, titleLabelY, TITLE, false);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SUBTLE, false);
    }
}
