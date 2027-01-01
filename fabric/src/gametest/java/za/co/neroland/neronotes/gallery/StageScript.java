package za.co.neroland.neronotes.gallery;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neronotes.band.Song;
import za.co.neroland.neronotes.band.StageMode;
import za.co.neroland.neronotes.block.BeatLightBlock;
import za.co.neroland.neronotes.block.CueBoxBlock;
import za.co.neroland.neronotes.block.entity.StageDeskBlockEntity;
import za.co.neroland.neronotes.client.play.StageClient;
import za.co.neroland.neronotes.client.play.StageView;
import za.co.neroland.neronotes.command.GalleryDemoScore;
import za.co.neroland.neronotes.item.CustomDiskItem;
import za.co.neroland.neronotes.item.DiskContents;
import za.co.neroland.neronotes.item.NeroNotesItems;
import za.co.neroland.neronotes.menu.StageDeskMenu;

/** DEV ONLY: one song and one jam on a small stage, played with the real keys. */
@SuppressWarnings("UnstableApiUsage")
final class StageScript {

    private StageScript() {
    }

    static void run(ClientGameTestContext context, TestSingleplayerContext world, Path out) {
        BlockPos at = context.computeOnClient(mc -> mc.player.blockPosition());
        BlockPos desk = at.offset(0, 0, 4);
        command(world, "fill %d %d %d %d %d %d black_concrete", at.offset(-6, -1, -2), at.offset(6, -1, 8));
        command(world, "fill %d %d %d %d %d %d air", at.offset(-6, 0, -2), at.offset(6, 5, 8));
        block(world, desk, "stage_desk[facing=north]");
        for (int i = 0; i < 4; i++) {
            block(world, at.offset(3 - 2 * i, 0, 2), "stage_monitor[facing=north,part=" + (i + 1) + "]");
            block(world, at.offset(3 - 2 * i, 0, 6), "beat_light[color=" + new String[] {"red", "lime", "cyan", "magenta"}[i]
                    + ",follow=" + i + "]");
        }
        block(world, at.offset(-5, 0, 4), "cue_box[facing=north]");
        command(world, "tp @a %d %d %d 0 25", at);
        world.getServer().runCommand("item replace entity @a weapon.mainhand with neronotes:"
                + za.co.neroland.neronotes.instrument.Instrument.PLASMA_DRUMS.id());
        context.waitTicks(60);
        world.getServer().runOnServer(server -> {
            StageDeskBlockEntity entity = desk(server.overworld(), desk);
            entity.disks().setItem(0, CustomDiskItem.createStack(NeroNotesItems.CUSTOM_DISK.get(),
                    new DiskContents(GalleryDemoScore.build(), "Test Song", UUID.randomUUID(), "", true, za.co.neroland.neronotes.voice.VoiceFamily.PERCUSSION.id())));
        });
        BandClientGameTest.shoot(context, out, "stage_blocks");

        use(context, desk);
        context.waitTicks(10);
        BandClientGameTest.check(context.computeOnClient(mc -> mc.player.containerMenu instanceof StageDeskMenu), "the desk does not open");
        press(context, StageDeskMenu.BUTTON_JOIN);
        press(context, StageDeskMenu.BUTTON_PART);
        context.waitTicks(15);
        BandClientGameTest.shoot(context, out, "stage_desk_screen");
        press(context, StageDeskMenu.BUTTON_PLAY);
        context.runOnClient(mc -> mc.player.closeContainer());
        BandClientGameTest.check(context.computeOnClient(mc -> StageClient.own() != null), "the player is not in the band");

        Set<Integer> struck = new HashSet<>();
        Set<Boolean> lamp = new HashSet<>();
        Set<Boolean> cue = new HashSet<>();
        boolean shot = false;
        for (int tick = 0; tick < 260; tick++) {
            int lane = context.computeOnClient(mc -> due(struck));
            if (lane >= 0) {
                context.getInput().pressKey(InputConstants.getKey("key.keyboard." + (lane + 1)).getValue());
            }
            context.waitTicks(1);
            lamp.add(context.computeOnClient(mc -> mc.level.getBlockState(at.offset(3, 0, 6)).getValue(BeatLightBlock.LIT)));
            cue.add(context.computeOnClient(mc -> mc.level.getBlockState(at.offset(-5, 0, 4)).getValue(CueBoxBlock.POWERED)));
            if (!shot && struck.size() == 6) {
                shot = true;
                BandClientGameTest.shoot(context, out, "stage_song");
            }
        }
        BandClientGameTest.shoot(context, out, "stage_result");
        String result = context.computeOnClient(mc -> StageClient.own() == null ? "no stage" : StageClient.own().tally().toString());
        System.out.println("[bands] struck " + struck.size() + ", lamp " + lamp + ", cue " + cue + ", " + result);
        BandClientGameTest.check(struck.size() > 10, "no part to play");
        BandClientGameTest.check(lamp.size() == 2, "the Beat Light does not flash");
        BandClientGameTest.check(cue.size() == 2, "the Cue Box gives no signal");

        world.getServer().runOnServer(server -> {
            StageDeskBlockEntity entity = desk(server.overworld(), desk);
            entity.stage().stop();
            entity.mode(StageMode.JAM);
        });
        context.waitTicks(5);
        use(context, desk);
        context.waitTicks(5);
        press(context, StageDeskMenu.BUTTON_PLAY);
        context.runOnClient(mc -> mc.player.closeContainer());
        context.waitTicks(80);
        context.getInput().pressKey(InputConstants.getKey("key.keyboard.2").getValue());
        context.waitTicks(2);
        BandClientGameTest.shoot(context, out, "stage_jam");
        BandClientGameTest.check(context.computeOnClient(mc -> StageClient.own() != null && StageClient.own().jam()
                && StageClient.own().playing()), "the jam does not run");
        use(context, at.offset(-5, 0, 4));
        context.waitTicks(5);
        context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, 2));
        context.waitTicks(5);
        BandClientGameTest.shoot(context, out, "cue_box_screen");
        context.runOnClient(mc -> mc.player.closeContainer());
    }

    /** The lane of the next note of the player's part, once it is due. */
    private static int due(Set<Integer> struck) {
        StageView stage = StageClient.own();
        Song.Part part = stage == null || !stage.playing() ? null : stage.part();
        if (part == null) {
            return -1;
        }
        for (Song.Gem gem : part.gems()) {
            if (Math.abs(gem.ms() - stage.now()) < 45 && struck.add(gem.index())) {
                return gem.lane();
            }
        }
        return -1;
    }

    private static StageDeskBlockEntity desk(ServerLevel level, BlockPos pos) {
        return (StageDeskBlockEntity) level.getBlockEntity(pos);
    }

    private static void press(ClientGameTestContext context, int button) {
        context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, button));
        context.waitTicks(3);
    }

    private static void use(ClientGameTestContext context, BlockPos pos) {
        context.runOnClient(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false)));
    }

    private static void block(TestSingleplayerContext world, BlockPos pos, String block) {
        command(world, "setblock %d %d %d neronotes:" + block, pos);
    }

    private static void command(TestSingleplayerContext world, String format, BlockPos... places) {
        Object[] numbers = new Object[places.length * 3];
        for (int i = 0; i < places.length; i++) {
            numbers[i * 3] = places[i].getX();
            numbers[i * 3 + 1] = places[i].getY();
            numbers[i * 3 + 2] = places[i].getZ();
        }
        world.getServer().runCommand(String.format(java.util.Locale.ROOT, format, numbers));
    }
}
