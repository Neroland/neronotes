package za.co.neroland.neronotes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import za.co.neroland.neronotes.band.Cue;
import za.co.neroland.neronotes.menu.CueBoxMenu;

/** The Cue Box: what it waits for and, for one bar, which. */
public class CueBoxScreen extends AbstractContainerScreen<CueBoxMenu> {

    private static final int W = 176;
    private static final int H = 82;
    private static final int INK = 0xFF05080D;
    private static final int PANEL = 0xFF0B0F16;
    private static final int PANEL_EDGE = 0xFF232B36;
    private static final int TITLE = 0xFFD6ECFF;
    private static final int SUBTLE = 0xFF8DA0B4;
    private static final int ACCENT = 0xFF00E5FF;
    private static final String[] STEPS = {"-10", "-1", "+1", "+10"};
    private static final int[] STEP_X = {8, 36, 116, 144};

    private final NotesButton[] cues = new NotesButton[Cue.values().length];
    private final NotesButton[] steps = new NotesButton[STEPS.length];

    public CueBoxScreen(CueBoxMenu menu, Inventory playerInventory, Component title) {
        //? if >=26.1 {
        super(menu, playerInventory, title, W, H);
        //?} else {
        /*super(menu, playerInventory, title);
        this.imageWidth = W;
        this.imageHeight = H;
        *///?}
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < cues.length; i++) {
            cues[i] = button(8 + i % 2 * 81, 30 + i / 2 * 15, 79,
                    Component.translatable("neronotes.cue." + Cue.values()[i].name().toLowerCase(java.util.Locale.ROOT)),
                    CueBoxMenu.BUTTON_CUE + i);
        }
        for (int i = 0; i < steps.length; i++) {
            steps[i] = button(STEP_X[i], 62, 24, Component.literal(STEPS[i]), CueBoxMenu.BUTTON_BAR + i);
        }
        update();
    }

    private NotesButton button(int x, int y, int width, Component text, int id) {
        return addRenderableWidget(new NotesButton(leftPos + x, topPos + y, width, 13, text, ACCENT, pressed -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            }
        }));
    }

    @Override
    public void containerTick() {
        super.containerTick();
        update();
    }

    private void update() {
        for (int i = 0; i < cues.length; i++) {
            cues[i].setSelected(menu.cue().ordinal() == i);
        }
        for (NotesButton step : steps) {
            step.show(menu.cue() == Cue.ONE_BAR);
        }
    }

    //? if >=26.1 {
    @Override
    //? if >=26.4 {
    public void extractContents(GuiGraphicsExtractor graphics) {
    //?} else {
    /*public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    *///?}
        extractPanel(graphics);
        //? if >=26.4 {
        super.extractContents(graphics);
        //?} else {
        /*super.extractContents(graphics, mouseX, mouseY, partialTick);
        *///?}
    }

    @Override
    //? if >=26.4 {
    protected void extractLabels(GuiGraphicsExtractor graphics) {
    //?} else {
    /*protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    *///?}
        labels(graphics);
    }
    //?} else {
    /*@Override
    protected void renderBg(GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        extractPanel(graphics);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        labels(graphics);
    }
    *///?}

    private void extractPanel(GuiGraphicsExtractor graphics) {
        graphics.fill(leftPos, topPos, leftPos + W, topPos + H, INK);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + W - 1, topPos + H - 1, PANEL_EDGE);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + W - 2, topPos + H - 2, PANEL);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + W - 2, topPos + 3, ACCENT);
    }

    private void labels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title.getString(), 8, 6, TITLE, false);
        graphics.text(font, Component.translatable("neronotes.cue.when").getString(), 8, 18, SUBTLE, false);
        if (menu.cue() == Cue.ONE_BAR) {
            String bar = Component.translatable("neronotes.cue.at_bar", menu.bar()).getString();
            graphics.text(font, bar, (W - font.width(bar)) / 2, 65, TITLE, false);
        }
    }
}
