package za.co.neroland.neronotes.demo;

//? if >=26.3 {
import java.util.List;
import java.util.UUID;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;
import za.co.neroland.nerolandcore.registry.ModBlocks;

import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.block.BeatLightBlock;
import za.co.neroland.neronotes.block.CueBoxBlock;
import za.co.neroland.neronotes.block.NeroNotesBlocks;
import za.co.neroland.neronotes.block.PatternWallBlock;
import za.co.neroland.neronotes.block.VoicePedestalBlock;
import za.co.neroland.neronotes.block.entity.ResonantBlockEntity;
import za.co.neroland.neronotes.block.StageDeskBlock;
import za.co.neroland.neronotes.block.StageMonitorBlock;
import za.co.neroland.neronotes.block.entity.ResonatorBlockEntity;
import za.co.neroland.neronotes.block.entity.StageDeskBlockEntity;
import net.minecraft.world.item.DyeColor;
import za.co.neroland.neronotes.item.DiskContents;
import za.co.neroland.neronotes.item.NeroNotesDataComponents;
import za.co.neroland.neronotes.item.NeroNotesItems;
import za.co.neroland.neronotes.library.LibraryStore;
import za.co.neroland.neronotes.score.ScoreCodec;
import za.co.neroland.neronotes.score.ScoreSizeException;
import za.co.neroland.neronotes.voice.VoiceFamily;

// NeroNotes' exhibit in a Neroland Core Nero Mods Demo world: five stops facing the path through the middle of the
// plot. North: the Disk Exchanger, the stage with its playing Resonator, and a charged Harmonic Gate. South: a row of
// tuned chimes and the composer's desk. The Resonator stands in the middle of the plot because a voice carries 16
// blocks, which keeps its music off the neighbouring plots. Its channel belongs to EXHIBIT_OWNER, a made-up id;
// nothing about the player is read or stored.
public final class NeroNotesDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(41, 21);

    // A Resonator only plays on a channel someone owns. No player has this id.
    private static final UUID EXHIBIT_OWNER = UUID.nameUUIDFromBytes("neronotes:demo_exhibit".getBytes(
            java.nio.charset.StandardCharsets.UTF_8));

    // What a disk carries when its composer is unknown (as the Disk Exchanger writes it).
    private static final UUID NO_COMPOSER = new UUID(0L, 0L);

    // Two octaves of a pentatonic scale, so any order of taps sounds right.
    private static final int[] CHIMES = {60, 62, 64, 67, 69, 72, 74, 76};

    public static void register() {
        try {
            DemoRegistry.register(new NeroNotesDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroNotesCommon.LOGGER.warn("[NeroNotes] demo module not registered: {}", e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroNotesCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.neronotes.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, "textures/item/custom_disk.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.neronotes.guide.1"),
                Component.translatable("demo.neronotes.guide.2"),
                Component.translatable("demo.neronotes.guide.3"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        library(ctx);
        gate(ctx);
        chimes(ctx);
        desk(ctx);
        stage(ctx);
        band(ctx);
    }

    // Two wings of Resonant Blocks around the Resonator, one family to a column. It plays from the start and carries
    // on after the world is reopened.
    private static void stage(DemoBuildContext ctx) {
        floor(ctx, 8, 2, 18, 7);
        VoiceFamily[] west = {VoiceFamily.DEEP_BASS, VoiceFamily.LOW_DRONE, VoiceFamily.HIGH_LEAD};
        VoiceFamily[] east = {VoiceFamily.PERCUSSION, VoiceFamily.SUB_PAD, VoiceFamily.GLASSY_PLUCK};
        for (int i = 0; i < 3; i++) {
            for (int y = 1; y <= 4 - i; y++) {
                ctx.set(ctx.at(11 - i, y, 3 + i), resonant(west[i]).defaultBlockState());
                ctx.set(ctx.at(15 + i, y, 3 + i), resonant(east[i]).defaultBlockState());
            }
        }
        ctx.set(ctx.at(13, 1, 5), Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        ctx.set(ctx.at(13, 2, 5), NeroNotesBlocks.RESONATOR.get().defaultBlockState());
        if (ctx.level().getBlockEntity(ctx.at(13, 2, 5)) instanceof ResonatorBlockEntity resonator) {
            resonator.initializeOwner(ctx.level(), EXHIBIT_OWNER);
            resonator.setScore(DemoScores.stage());
            resonator.startPlaybackAs(EXHIBIT_OWNER);
        }
        sign(ctx, "stage", 13, 6, 5);
    }

    // A stage for the visitors themselves: a desk nobody owns, so anybody may start it, and the instruments to play on it.
    private static void band(DemoBuildContext ctx) {
        floor(ctx, 28, 2, 39, 8);
        for (int y = 1; y <= 5; y++) {
            ctx.set(ctx.at(28, y, 2), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            ctx.set(ctx.at(39, y, 2), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        }
        DyeColor[] colours = {DyeColor.MAGENTA, DyeColor.CYAN, DyeColor.YELLOW, DyeColor.LIME};
        for (int x = 29; x <= 38; x++) {
            for (int y = 1; y <= 4; y++) {
                ctx.set(ctx.at(x, y, 2), Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
            ctx.set(ctx.at(x, 5, 2), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            ctx.set(ctx.at(x, 5, 3), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        }
        for (int i = 0; i < 4; i++) {
            ctx.set(ctx.at(30 + 2 * i + i / 2, 4, 3), NeroNotesBlocks.BEAT_LIGHT.get().defaultBlockState()
                    .setValue(BeatLightBlock.FACING, Direction.DOWN).setValue(BeatLightBlock.COLOR, colours[i])
                    .setValue(BeatLightBlock.FOLLOW, i + 1));
            ctx.set(ctx.at(30 + 2 * i + i / 2, 1, 7), NeroNotesBlocks.STAGE_MONITOR.get().defaultBlockState()
                    .setValue(StageMonitorBlock.FACING, Direction.NORTH).setValue(StageMonitorBlock.PART, i + 1));
        }
        ctx.set(ctx.at(33, 1, 3), NeroNotesBlocks.STAGE_DESK.get().defaultBlockState()
                .setValue(StageDeskBlock.FACING, Direction.SOUTH));
        if (ctx.level().getBlockEntity(ctx.at(33, 1, 3)) instanceof StageDeskBlockEntity desk) {
            desk.disks().setItem(0, disk(new DemoScores.Piece("Starlight Parade", "high_lead", DemoScores.song())));
            List<DemoScores.Piece> pieces = DemoScores.library();
            desk.disks().setItem(1, disk(pieces.get(1)));
        }
        ctx.set(ctx.at(36, 1, 3), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        if (ctx.level().getBlockEntity(ctx.at(36, 1, 3)) instanceof ChestBlockEntity chest) {
            int slot = 10;
            for (var instrument : NeroNotesItems.INSTRUMENTS.values()) {
                chest.setItem(slot++, new ItemStack(instrument.get()));
            }
        }
        ctx.set(ctx.at(30, 1, 3), NeroNotesBlocks.CUE_BOX.get().defaultBlockState()
                .setValue(CueBoxBlock.FACING, Direction.SOUTH));
        ctx.set(ctx.at(29, 1, 3), Blocks.REDSTONE_LAMP.defaultBlockState());
        sign(ctx, "band", 33, 7, 5);
    }

    // A Disk Exchanger over a library with three pieces in it, and a chest with the disks to use it.
    private static void library(DemoBuildContext ctx) {
        floor(ctx, 1, 3, 5, 7);
        List<DemoScores.Piece> pieces = DemoScores.library();
        for (int x = 1; x <= 5; x++) {
            for (int y = 1; y <= 3; y++) {
                ctx.set(ctx.at(x, y, 3), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
        }
        for (int i = 0; i < pieces.size(); i++) {
            GlowItemFrame frame = new GlowItemFrame(ctx.level(), ctx.at(2 + i, 3, 4), Direction.SOUTH);
            frame.setItem(disk(pieces.get(i)), false);
            ctx.level().addFreshEntity(frame);
        }
        ctx.set(ctx.at(2, 1, 5), NeroNotesBlocks.DISK_EXCHANGER.get().defaultBlockState());
        ctx.set(ctx.at(4, 1, 5), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        if (ctx.level().getBlockEntity(ctx.at(4, 1, 5)) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(NeroNotesItems.BLANK_DISK.get(), 16));
            for (int i = 0; i < pieces.size(); i++) {
                chest.setItem(2 + i, disk(pieces.get(i)));
            }
        }
        publish(ctx.level(), pieces);
        sign(ctx, "library", 3, 5, 5);
    }

    // The library rows are published under the made-up id and then cut loose from it, so they name nobody.
    private static void publish(ServerLevel level, List<DemoScores.Piece> pieces) {
        LibraryStore store = LibraryStore.get(level.getServer());
        for (DemoScores.Piece piece : pieces) {
            try {
                store.publish(piece.title(), EXHIBIT_OWNER, "", true, piece.familyId(),
                        ScoreCodec.toBytes(piece.score(), ScoreCodec.HARD_BUDGET_CEILING_BYTES),
                        Integer.MAX_VALUE, Integer.MAX_VALUE, false);
            } catch (ScoreSizeException e) {
                throw new IllegalStateException("demo piece over the disk budget", e);
            }
        }
        store.anonymiseAuthor(EXHIBIT_OWNER);
    }

    private static ItemStack disk(DemoScores.Piece piece) {
        ItemStack stack = new ItemStack(NeroNotesItems.CUSTOM_DISK.get());
        stack.set(NeroNotesDataComponents.DISK_CONTENTS.get(), new DiskContents(piece.score(), piece.title(),
                NO_COMPOSER, "", true, piece.familyId()));
        return stack;
    }

    // An arch with the Harmonic Gate in it, kept charged by Core's endless battery.
    private static void gate(DemoBuildContext ctx) {
        floor(ctx, 21, 3, 25, 7);
        for (int x = 21; x <= 25; x++) {
            for (int y = 1; y <= 4; y++) {
                boolean frame = x == 21 || x == 25 || y == 4;
                ctx.set(ctx.at(x, y, 4), (frame ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.STAINED_GLASS.purple())
                        .defaultBlockState());
            }
        }
        ctx.set(ctx.at(23, 1, 5), NeroNotesBlocks.HARMONIC_GATE.get().defaultBlockState());
        ctx.set(ctx.at(24, 1, 5), ModBlocks.CREATIVE_BATTERY.get().defaultBlockState());
        sign(ctx, "gate", 23, 6, 5);
    }

    // Eight tuned Resonant Blocks climbing like a staircase, the low notes on the visitor's left.
    private static void chimes(DemoBuildContext ctx) {
        floor(ctx, 3, 13, 12, 16);
        for (int i = 0; i < CHIMES.length; i++) {
            int top = 1 + i / 2;
            for (int y = 1; y < top; y++) {
                ctx.set(ctx.at(11 - i, y, 14), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
            ctx.set(ctx.at(11 - i, top, 14), resonant(VoiceFamily.SYNTH_TEXTURE).defaultBlockState());
            if (ctx.level().getBlockEntity(ctx.at(11 - i, top, 14)) instanceof ResonantBlockEntity chime) {
                chime.receiveResonance(CHIMES[i]);
            }
        }
        sign(ctx, "chimes", 9, 5, 14);
    }

    // The Soundforge's composing blocks, so a visitor knows what waits behind the gate.
    private static void desk(DemoBuildContext ctx) {
        floor(ctx, 15, 13, 23, 18);
        ctx.set(ctx.at(17, 1, 14), NeroNotesBlocks.TRANSPORT_LECTERN.get().defaultBlockState());
        ctx.set(ctx.at(19, 1, 14), NeroNotesBlocks.DISK_PRESS.get().defaultBlockState());
        ctx.set(ctx.at(21, 1, 14), NeroNotesBlocks.PUBLISH_LECTERN.get().defaultBlockState());
        for (int i = 0; i < 7; i++) {
            ctx.set(ctx.at(16 + i, 1, 17), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            ctx.set(ctx.at(16 + i, 2, 17), NeroNotesBlocks.VOICE_PEDESTAL.get().defaultBlockState()
                    .setValue(VoicePedestalBlock.FAMILY, i));
        }
        for (int layer = 0; layer < 4; layer++) {
            ctx.set(ctx.at(16 + 2 * layer, 3, 17), NeroNotesBlocks.PATTERN_WALL.get().defaultBlockState()
                    .setValue(PatternWallBlock.LAYER, layer));
        }
        sign(ctx, "desk", 19, 5, 15);
    }

    private static Block resonant(VoiceFamily family) {
        return NeroNotesBlocks.RESONANT_BLOCKS.get(family).get();
    }

    // Polished blackstone under a stop, the floor of the Soundforge.
    private static void floor(DemoBuildContext ctx, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
                ctx.set(ctx.at(x, 0, z), (rim ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE)
                        .defaultBlockState());
            }
        }
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(ctx.at(x, y, z), List.of(Component.translatable("demo.neronotes." + stop + ".title"),
                Component.translatable("demo.neronotes." + stop + ".try")));
    }
}
//?}
