package za.co.neroland.neronotes.client.play;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import za.co.neroland.neronotes.band.CrowdRules;
import za.co.neroland.neronotes.band.Grade;
import za.co.neroland.neronotes.band.JamClock;
import za.co.neroland.neronotes.band.Song;
import za.co.neroland.neronotes.band.Tally;
import za.co.neroland.neronotes.instrument.Keys;
import za.co.neroland.neronotes.instrument.Scale;
import za.co.neroland.neronotes.network.StageStatePayload;

/** What a player in a band sees: the notes coming down to the eight keys, or the beat of a jam, and how the others do. */
final class StageHud {

    private static final int GOOD = 0xFF39FF14;
    private static final int FAIR = 0xFFFFC53D;
    private static final int BAD = 0xFFFF2975;
    private static final int TALLEST = 110;
    private static final int LEFT_FREE = 24;
    private static final long GRADE_NANOS = 450_000_000L;
    private static final long RESULT_NANOS = 7_000_000_000L;

    private StageHud() {
    }

    /** Draws upwards from {@code bottom}, as wide as the keys below. */
    static void render(GuiGraphicsExtractor graphics, StageView view, int left, int width, int bottom, int accent) {
        Font font = Minecraft.getInstance().font;
        int top = bottom;
        if (view.playing() && view.jam()) {
            top = jam(graphics, font, view, left, width, bottom, accent);
        } else if (view.playing() && view.part() != null) {
            top = highway(graphics, font, view, left, width, bottom, accent);
        } else if (view.playing()) {
            top = line(graphics, font, Component.translatable("neronotes.stage.hud.no_part").getString(), left, width, bottom);
        } else {
            Tally result = view.result(RESULT_NANOS);
            String text = result != null
                    ? Component.translatable("neronotes.stage.hud.result", result.percent(), result.hits(), result.gems(),
                            result.best()).getString()
                    : Component.translatable("neronotes.stage.hud.waiting").getString();
            top = line(graphics, font, text, left, width, bottom);
        }
        band(graphics, font, view, left + width + 3, top);
    }

    private static int line(GuiGraphicsExtractor graphics, Font font, String text, int left, int width, int bottom) {
        int top = bottom - 15;
        panel(graphics, left, top, width, 14);
        String fit = font.plainSubstrByWidth(text, width - 6);
        graphics.text(font, fit, left + (width - font.width(fit)) / 2, top + 3, PlayHud.TEXT, false);
        return top;
    }

    private static void panel(GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
        graphics.fill(left - 1, top - 1, left + width + 1, top + height + 1, PlayHud.EDGE);
        graphics.fill(left, top, left + width, top + height, PlayHud.PANEL);
    }

    // ------------------------------------------------------------------ a song

    private static int highway(GuiGraphicsExtractor graphics, Font font, StageView view, int left, int width, int bottom,
                               int accent) {
        int height = Math.min(TALLEST, bottom - LEFT_FREE);
        int top = bottom - height;
        panel(graphics, left, top, width, height - 1);
        double now = view.now();
        Song song = view.song();
        Song.Part part = view.part();
        int lanesTop = top + 14;
        int line = bottom - 9;
        int step = PlayHud.PAD_WIDTH + PlayHud.GAP;
        int first = left + PlayHud.INSET;
        for (int lane = 0; lane < Scale.NOTES; lane++) {
            int x = first + lane * step;
            graphics.fill(x, lanesTop, x + PlayHud.PAD_WIDTH, bottom - 2, Playing.lit(lane) ? 0xFF1B2634 : PlayHud.TROUGH);
        }
        // Bar lines give the eye something to count by.
        double beat = view.beatMs();
        for (long i = (long) Math.ceil(now / beat); i * beat < now + StageView.AHEAD_MS; i++) {
            int y = y(i * beat - now, lanesTop, line);
            graphics.fill(first, y, left + width - PlayHud.INSET, y + 1,
                    Math.floorMod(i, 4) == 0 ? 0xFF3A4656 : PlayHud.EDGE);
        }
        graphics.fill(first, line - 1, left + width - PlayHud.INSET, line + 1, accent);
        List<Song.Gem> gems = part.gems();
        for (int i = view.cursor(); i < gems.size() && gems.get(i).ms() < now + StageView.AHEAD_MS; i++) {
            if (view.judged(i)) {
                continue;
            }
            Song.Gem gem = gems.get(i);
            int y = y(gem.ms() - now, lanesTop, line);
            int x = first + gem.lane() * step + 2;
            boolean close = Grade.of(gem.ms() - now) == Grade.PERFECT;
            graphics.fill(x, Math.max(lanesTop, y - 3), x + PlayHud.PAD_WIDTH - 4, Math.min(bottom - 2, y + 3),
                    close ? 0xFFFFFFFF : accent);
            graphics.fill(x, Math.max(lanesTop, y - 3), x + PlayHud.PAD_WIDTH - 4, Math.max(lanesTop, y - 2), 0xFFD6ECFF);
        }

        Tally tally = view.tally();
        String score = Component.translatable("neronotes.stage.hud.score", tally.percent(), tally.streak()).getString();
        graphics.text(font, score, left + width - PlayHud.INSET - font.width(score), top + 4, PlayHud.TEXT, false);
        graphics.text(font, font.plainSubstrByWidth(Component.translatable("neronotes.stage.hud.song", view.state().title(),
                view.state().part() + 1).getString(), width - font.width(score) - 18), left + PlayHud.INSET, top + 4,
                PlayHud.TEXT, false);
        int done = (int) (width * Math.max(0, Math.min(1, now / song.lengthMs())));
        graphics.fill(left, top, left + width, top + 1, PlayHud.EDGE);
        graphics.fill(left, top, left + done, top + 1, accent);

        String word = null;
        int colour = PlayHud.TEXT;
        Grade shown = view.shown(GRADE_NANOS);
        if (now < 0) {
            word = Integer.toString((int) Math.ceil(-now / beat));
        } else if (shown != null) {
            word = Component.translatable(shown.translationKey()).getString();
            colour = colour(shown);
        }
        if (word != null) {
            int w = font.width(word);
            int x = left + (width - w) / 2;
            int y = lanesTop + (line - lanesTop) / 2 - 4;
            graphics.fill(x - 4, y - 3, x + w + 4, y + 11, PlayHud.PANEL);
            graphics.text(font, word, x, y, colour, false);
        }
        return top;
    }

    private static int y(double inMs, int top, int line) {
        return line - (int) Math.round(inMs / StageView.AHEAD_MS * (line - top));
    }

    private static int colour(Grade grade) {
        return grade == Grade.MISS ? BAD : grade == Grade.OK ? FAIR : GOOD;
    }

    // ------------------------------------------------------------------ a jam

    private static int jam(GuiGraphicsExtractor graphics, Font font, StageView view, int left, int width, int bottom,
                           int accent) {
        int height = 30;
        int top = bottom - height;
        panel(graphics, left, top, width, height - 1);
        StageStatePayload state = view.state();
        String key = Component.translatable("neronotes.stage.hud.jam", Keys.name(state.key()),
                Component.translatable(state.is(StageStatePayload.MINOR) ? "neronotes.stage.minor" : "neronotes.stage.major"),
                state.tempo()).getString();
        graphics.text(font, key, left + PlayHud.INSET, top + 4, PlayHud.TEXT, false);
        double now = view.now();
        double beats = now / view.beatMs();
        String bar = now < 0 ? Integer.toString((int) Math.ceil(-beats))
                : Component.translatable("neronotes.stage.hud.bar", (int) (beats / JamClock.BEATS) + 1).getString();
        graphics.text(font, bar, left + width - PlayHud.INSET - font.width(bar), top + 4, PlayHud.SUBTLE, false);
        int room = width - 2 * PlayHud.INSET;
        int current = Math.floorMod((int) Math.floor(beats), JamClock.BEATS);
        for (int i = 0; i < JamClock.BEATS; i++) {
            int x = left + PlayHud.INSET + i * room / JamClock.BEATS;
            int end = left + PlayHud.INSET + (i + 1) * room / JamClock.BEATS - 2;
            graphics.fill(x, top + 16, end, top + 24, PlayHud.TROUGH);
            if (i == current) {
                int reach = x + (int) ((end - x) * (beats - Math.floor(beats)));
                graphics.fill(x, top + 16, Math.max(x + 2, reach), top + 24, i == 0 ? 0xFFFFFFFF : accent);
            }
        }
        return top;
    }

    // ------------------------------------------------------------------ the others

    private static void band(GuiGraphicsExtractor graphics, Font font, StageView view, int left, int top) {
        Minecraft minecraft = Minecraft.getInstance();
        int width = Math.min(84, graphics.guiWidth() - left - 3);
        if (width < 30 || minecraft.level == null) {
            return;
        }
        int row = 0;
        if (view.state().is(StageStatePayload.CONCERT) && !view.idle()) {
            int y = top + row++ * 12;
            graphics.fill(left, y, left + width, y + 11, PlayHud.PANEL);
            int value = view.state().applause();
            graphics.fill(left, y + 9, left + width * value / 100, y + 11, value >= CrowdRules.CHEER ? GOOD : FAIR);
            String crowd = Component.translatable("neronotes.stage.hud.crowd", view.state().listeners()).getString();
            graphics.text(font, font.plainSubstrByWidth(crowd, width - 4), left + 3, y + 1, PlayHud.TEXT, false);
        }
        for (StageStatePayload.Performer one : view.state().band()) {
            Entity entity = minecraft.level.getEntity(one.entityId());
            if (entity == null || entity == minecraft.player) {
                continue;
            }
            int y = top + row++ * 12;
            graphics.fill(left, y, left + width, y + 11, PlayHud.PANEL);
            StageView.Light light = view.light(one.entityId());
            graphics.fill(left + 2, y + 3, left + 7, y + 8,
                    light == null || view.jam() ? PlayHud.SUBTLE : colour(light.grade()));
            String name = entity.getName().getString();
            if (one.part() != StageStatePayload.NO_PART && !view.jam()) {
                name = one.part() + 1 + " " + name;
            }
            graphics.text(font, font.plainSubstrByWidth(name, width - 11), left + 10, y + 2, PlayHud.TEXT, false);
        }
    }
}
