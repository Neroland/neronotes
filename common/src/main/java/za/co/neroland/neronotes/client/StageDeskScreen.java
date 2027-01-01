package za.co.neroland.neronotes.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import za.co.neroland.neronotes.band.Song;
import za.co.neroland.neronotes.band.StageMode;
import za.co.neroland.neronotes.client.play.StageClient;
import za.co.neroland.neronotes.instrument.Keys;
import za.co.neroland.neronotes.menu.StageDeskMenu;
import za.co.neroland.neronotes.network.DeskPlayersPayload;

/** The Stage Desk: the set list and the settings on the left, the band on the right. */
public class StageDeskScreen extends AbstractContainerScreen<StageDeskMenu> {

    private static final int W = 248;
    private static final int H = 222;

    private static final int INK = 0xFF05080D;
    private static final int PANEL = 0xFF0B0F16;
    private static final int PANEL_EDGE = 0xFF232B36;
    private static final int TROUGH = 0xFF10161F;
    private static final int TITLE = 0xFFD6ECFF;
    private static final int SUBTLE = 0xFF8DA0B4;
    private static final int ACCENT = 0xFF00E5FF;
    private static final int GOOD = 0xFF39FF14;

    private static final int LEFT = 8;
    private static final int LEFT_W = 112;
    private static final int RIGHT = 128;
    private static final int RIGHT_W = 112;
    private static final int LIST_Y = 69;
    private static final int ROW = 12;

    private NotesButton mode;
    private NotesButton slower;
    private NotesButton faster;
    private NotesButton keyDown;
    private NotesButton keyUp;
    private NotesButton minor;
    private NotesButton open;
    private NotesButton concert;
    private NotesButton tip;
    private NotesButton play;
    private NotesButton join;
    private final List<NotesButton> parts = new ArrayList<>();
    private final List<NotesButton> invites = new ArrayList<>();

    public StageDeskScreen(StageDeskMenu menu, Inventory playerInventory, Component title) {
        //? if >=26.1 {
        super(menu, playerInventory, title, W, H);
        //?} else {
        /*super(menu, playerInventory, title);
        this.imageWidth = W;
        this.imageHeight = H;
        *///?}
    }

    private NotesButton button(int x, int y, int width, String key, int id) {
        return addRenderableWidget(new NotesButton(leftPos + x, topPos + y, width, 13, Component.translatable(key), ACCENT,
                pressed -> press(id)));
    }

    private void press(int id) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void init() {
        super.init();
        parts.clear();
        invites.clear();
        mode = button(LEFT, 42, LEFT_W, "neronotes.stage.mode.song", StageDeskMenu.BUTTON_MODE);
        slower = button(LEFT, 57, 14, "neronotes.stage.less", StageDeskMenu.BUTTON_SLOWER);
        faster = button(LEFT + LEFT_W - 14, 57, 14, "neronotes.stage.more", StageDeskMenu.BUTTON_FASTER);
        keyDown = button(LEFT, 72, 14, "neronotes.stage.less", StageDeskMenu.BUTTON_KEY_DOWN);
        keyUp = button(LEFT + 42, 72, 14, "neronotes.stage.more", StageDeskMenu.BUTTON_KEY_UP);
        minor = button(LEFT + 59, 72, LEFT_W - 59, "neronotes.stage.major", StageDeskMenu.BUTTON_MINOR);
        open = button(LEFT, 87, LEFT_W, "neronotes.stage.open", StageDeskMenu.BUTTON_OPEN);
        concert = button(LEFT, 102, LEFT_W, "neronotes.stage.rehearsal", StageDeskMenu.BUTTON_CONCERT);
        play = button(LEFT, 120, LEFT_W, "neronotes.stage.start", StageDeskMenu.BUTTON_PLAY);
        join = button(RIGHT, 20, RIGHT_W, "neronotes.stage.join", StageDeskMenu.BUTTON_JOIN);
        tip = button(RIGHT + RIGHT_W - 54, 20, 54, "neronotes.stage.tip", StageDeskMenu.BUTTON_TIP);
        for (int i = 0; i < Song.PARTS; i++) {
            NotesButton part = addRenderableWidget(new NotesButton(leftPos + RIGHT + 32 + i * 20, topPos + 37, 18, 13,
                    Component.literal(Integer.toString(i + 1)), ACCENT, pressed(StageDeskMenu.BUTTON_PART + i)));
            parts.add(part);
        }
        for (int i = 0; i < DeskPlayersPayload.MOST; i++) {
            NotesButton invite = addRenderableWidget(new NotesButton(leftPos + RIGHT + RIGHT_W - 36,
                    topPos + LIST_Y + i * ROW, 36, 11, Component.translatable("neronotes.stage.invite"), ACCENT,
                    pressed(StageDeskMenu.BUTTON_INVITE + i)));
            invites.add(invite);
        }
        update();
    }

    private net.minecraft.client.gui.components.Button.OnPress pressed(int id) {
        return button -> press(id);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        update();
    }

    private boolean is(int index) {
        return menu.value(index) != 0;
    }

    private void update() {
        boolean edit = is(StageDeskMenu.DATA_EDIT);
        boolean member = is(StageDeskMenu.DATA_MEMBER);
        boolean playing = is(StageDeskMenu.DATA_PHASE);
        boolean jam = jam();
        for (NotesButton setting : List.of(mode, slower, faster, keyDown, keyUp, minor, open, concert)) {
            setting.active = edit;
        }
        mode.active = edit && !playing;
        concert.active = edit && !playing;
        slower.active = edit && !playing;
        faster.active = edit && !playing;
        mode.setMessage(Component.translatable(jam ? "neronotes.stage.mode.jam" : "neronotes.stage.mode.song"));
        minor.setMessage(Component.translatable(is(StageDeskMenu.DATA_MINOR) ? "neronotes.stage.minor" : "neronotes.stage.major"));
        open.setMessage(Component.translatable(is(StageDeskMenu.DATA_OPEN) ? "neronotes.stage.open" : "neronotes.stage.invited_players"));
        concert.setMessage(Component.translatable(is(StageDeskMenu.DATA_CONCERT) ? "neronotes.stage.concert" : "neronotes.stage.rehearsal"));
        concert.setSelected(is(StageDeskMenu.DATA_CONCERT));
        play.setMessage(Component.translatable(playing ? "neronotes.stage.stop" : "neronotes.stage.start"));
        play.active = edit || member && is(StageDeskMenu.DATA_OPEN);
        join.setMessage(Component.translatable(member ? "neronotes.stage.leave" : "neronotes.stage.join"));
        int price = menu.value(StageDeskMenu.DATA_TIP);
        join.setWidth(price > 0 ? RIGHT_W - 58 : RIGHT_W);
        tip.show(price > 0);
        tip.active = is(StageDeskMenu.DATA_TIP_NOW);
        tip.setMessage(Component.translatable("neronotes.stage.tip", price));
        for (int i = 0; i < parts.size(); i++) {
            parts.get(i).setSelected(menu.value(StageDeskMenu.DATA_PART) == i + 1);
            parts.get(i).active = !jam;
        }
        List<DeskPlayersPayload.Row> rows = StageClient.deskPlayers(menu.containerId);
        for (int i = 0; i < invites.size(); i++) {
            invites.get(i).show(edit && i < rows.size() && rows.get(i).state() == 0);
        }
    }

    private boolean jam() {
        return menu.value(StageDeskMenu.DATA_MODE) == StageMode.JAM.ordinal();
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
        int l = leftPos;
        int t = topPos;
        graphics.fill(l, t, l + W, t + H, INK);
        graphics.fill(l + 1, t + 1, l + W - 1, t + H - 1, PANEL_EDGE);
        graphics.fill(l + 2, t + 2, l + W - 2, t + H - 2, PANEL);
        graphics.fill(l + 2, t + 2, l + W - 2, t + 3, ACCENT);
        graphics.fill(l + RIGHT - 5, t + 18, l + RIGHT - 4, t + 134, PANEL_EDGE);
        for (Slot slot : menu.slots) {
            graphics.fill(l + slot.x - 1, t + slot.y - 1, l + slot.x + 17, t + slot.y + 17, PANEL_EDGE);
            graphics.fill(l + slot.x, t + slot.y, l + slot.x + 16, t + slot.y + 16, TROUGH);
        }
    }

    private void labels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title.getString(), LEFT, 6, TITLE, false);
        graphics.text(font, Component.translatable("neronotes.stage.band").getString(), RIGHT, 6, TITLE, false);
        if (menu.tips() > 0) {
            String tips = Component.translatable("neronotes.stage.tips", menu.tips()).getString();
            graphics.text(font, tips, RIGHT + RIGHT_W - font.width(tips), 6, SUBTLE, false);
        }
        String speed = Component.translatable(jam() ? "neronotes.stage.tempo" : "neronotes.stage.speed",
                menu.value(jam() ? StageDeskMenu.DATA_TEMPO : StageDeskMenu.DATA_SPEED)).getString();
        centre(graphics, speed, LEFT + LEFT_W / 2, 60, TITLE);
        centre(graphics, Keys.name(menu.value(StageDeskMenu.DATA_KEY)), LEFT + 28, 75, TITLE);
        graphics.text(font, Component.translatable("neronotes.stage.part").getString(), RIGHT, 40, jam() ? SUBTLE : TITLE, false);
        graphics.text(font, Component.translatable("neronotes.stage.near").getString(), RIGHT, 57, SUBTLE, false);
        for (int i = 0; i < Song.PARTS; i++) {
            if ((menu.value(StageDeskMenu.DATA_TAKEN) & 1 << i) != 0) {
                graphics.fill(RIGHT + 32 + i * 20, 51, RIGHT + 50 + i * 20, 53, GOOD);
            }
        }
        List<DeskPlayersPayload.Row> rows = StageClient.deskPlayers(menu.containerId);
        if (rows.isEmpty()) {
            graphics.text(font, Component.translatable("neronotes.stage.nobody").getString(), RIGHT, LIST_Y + 2, SUBTLE, false);
        }
        for (int i = 0; i < rows.size(); i++) {
            DeskPlayersPayload.Row row = rows.get(i);
            Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(row.entityId());
            if (entity == null) {
                continue;
            }
            int y = LIST_Y + i * ROW;
            graphics.fill(RIGHT, y + 3, RIGHT + 5, y + 8, row.state() == 2 ? GOOD : row.state() == 1 ? ACCENT : PANEL_EDGE);
            graphics.text(font, font.plainSubstrByWidth(entity.getName().getString(),
                    RIGHT_W - 8 - (row.state() == 0 ? 38 : 0)), RIGHT + 8, y + 2, TITLE, false);
        }
    }

    private void centre(GuiGraphicsExtractor graphics, String text, int x, int y, int colour) {
        graphics.text(font, text, x - font.width(text) / 2, y, colour, false);
    }
}
