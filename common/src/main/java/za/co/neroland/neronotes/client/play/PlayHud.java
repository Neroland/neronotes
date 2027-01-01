package za.co.neroland.neronotes.client.play;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.instrument.Keys;
import za.co.neroland.neronotes.instrument.Scale;

/** The panel of somebody who is playing: eight keys with what they play, and the instrument, its octave and its scale. */
public final class PlayHud {

    static final int PANEL = 0xD00B0F16;
    static final int EDGE = 0xFF232B36;
    static final int TROUGH = 0xFF10161F;
    static final int TEXT = 0xFFD6ECFF;
    static final int SUBTLE = 0xFF8DA0B4;

    static final int PAD_WIDTH = 31;
    private static final int PAD_HEIGHT = 24;
    static final int GAP = 2;
    static final int INSET = 5;
    private static final int WIDTH = Scale.NOTES * PAD_WIDTH + (Scale.NOTES - 1) * GAP + 2 * INSET;
    private static final int HEIGHT = PAD_HEIGHT + 2 * 11 + 2 * INSET - 1;
    /** Above the hotbar, the hearts and the name of the held item. */
    private static final int ABOVE = 62;

    private PlayHud() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        Instrument instrument = Playing.instrument();
        if (instrument == null || minecraft.gui.hud.isHidden() || minecraft.gui.screen() != null) {
            return;
        }
        Font font = minecraft.font;
        StageView stage = StageClient.own();
        int accent = instrument.family().accentColour();
        int left = (graphics.guiWidth() - WIDTH) / 2;
        int top = graphics.guiHeight() - ABOVE - HEIGHT;
        if (stage != null) {
            StageHud.render(graphics, stage, left, WIDTH, top - 2, accent);
        }
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, EDGE);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, PANEL);
        graphics.fill(left, top, left + WIDTH, top + 1, accent);

        int line = top + INSET;
        graphics.text(font, Component.translatable(instrument.translationKey()).getString(), left + INSET, line, TEXT, false);
        if (!instrument.drums()) {
            String scale = Component.translatable("neronotes.play.scale", Keys.name(Playing.key()),
                    Component.translatable(Playing.scale().translationKey())).getString();
            right(graphics, font, scale, left + WIDTH - INSET, line, TEXT);
        }

        int y = line + 11;
        for (int pad = 0; pad < Scale.NOTES; pad++) {
            pad(graphics, font, instrument, pad, left + INSET + pad * (PAD_WIDTH + GAP), y, accent);
        }

        int hints = y + PAD_HEIGHT + 3;
        graphics.text(font, Component.translatable("neronotes.play.stop").getString(), left + INSET, hints, SUBTLE, false);
        if (!instrument.drums()) {
            String keys = Component.translatable("neronotes.play.keys", NoteKeys.octaveLabel(true), NoteKeys.octaveLabel(false),
                    Playing.octave() + 1, NoteKeys.scaleLabel()).getString();
            right(graphics, font, keys, left + WIDTH - INSET, hints, SUBTLE);
        }
    }

    private static void pad(GuiGraphicsExtractor graphics, Font font, Instrument instrument, int pad, int x, int y, int accent) {
        boolean lit = Playing.lit(pad);
        graphics.fill(x, y, x + PAD_WIDTH, y + PAD_HEIGHT, lit ? accent : TROUGH);
        graphics.fill(x, y + PAD_HEIGHT - 2, x + PAD_WIDTH, y + PAD_HEIGHT, accent);
        String note = instrument.drums()
                ? Component.translatable("neronotes.drum." + (pad + 1)).getString()
                : Keys.name(Playing.pitch(pad));
        int ink = lit ? 0xFF05080D : TEXT;
        centre(graphics, font, fit(font, note), x + PAD_WIDTH / 2, y + 3, ink);
        centre(graphics, font, fit(font, NoteKeys.label(pad).getString()), x + PAD_WIDTH / 2, y + 13, lit ? ink : SUBTLE);
    }

    private static String fit(Font font, String text) {
        return font.plainSubstrByWidth(text, PAD_WIDTH);
    }

    private static void centre(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int colour) {
        graphics.text(font, text, x - font.width(text) / 2, y, colour, false);
    }

    private static void right(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int colour) {
        graphics.text(font, text, x - font.width(text), y, colour, false);
    }
}
