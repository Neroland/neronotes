package za.co.neroland.neronotes.gallery;

import java.nio.file.Path;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.InteractionHand;

import za.co.neroland.neronotes.client.play.Playing;
import za.co.neroland.neronotes.instrument.Instrument;

/**
 * DEV ONLY: picks up every instrument in a real client, plays it with the real keys and takes a picture of each, in the
 * hand and from outside. Run it with {@code ./gradlew :fabric:26.4.1:testBands}; the pictures go to
 * {@code fabric/versions/26.4.1/build/band-capture/}.
 */
@SuppressWarnings("UnstableApiUsage")
public final class BandClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!Boolean.getBoolean("neroland.bands")) {
            return; // another client game test run of this source set
        }
        if (String.valueOf(System.getenv("NN_BANDS")).startsWith("duo")) {
            DuoScript.run(context, "duo-host".equals(System.getenv("NN_BANDS")));
            return;
        }
        Path out = Path.of(System.getProperty("neroland.bands.outDir"));
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(settings -> {
                    settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                    settings.setAllowCommands(true);
                })
                .create()) {
            world.getConnection().waitForChunksRender();
            context.getInput().resizeWindow(1280, 720);
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("weather clear");

            context.waitTicks(20);
            if ("concert".equals(System.getenv("NN_BANDS"))) {
                ConcertScript.run(context, world, out);
                return;
            }
            if (!"stage".equals(System.getenv("NN_BANDS"))) {
                for (Instrument instrument : Instrument.values()) {
                    play(context, world, instrument, out);
                }
            }
            StageScript.run(context, world, out);
            ConcertScript.run(context, world, out);
        }
    }

    private static void play(ClientGameTestContext context, TestSingleplayerContext world, Instrument instrument, Path out) {
        world.getServer().runCommand("item replace entity @a weapon.mainhand with neronotes:" + instrument.id());
        context.waitTicks(50);
        context.runOnClient(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        context.waitTicks(5);
        check(context.computeOnClient(mc -> Playing.instrument() == instrument), instrument.id() + " does not start playing");
        int slot = context.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
        context.getInput().pressKey(InputConstants.getKey("key.keyboard.3").getValue());
        context.getInput().pressKey(InputConstants.getKey("key.keyboard.5").getValue());
        context.waitTicks(1);
        check(context.computeOnClient(mc -> Playing.lit(4)), instrument.id() + " does not sound");
        shoot(context, out, instrument.id() + "_first");
        context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        context.runOnClient(mc -> mc.gui.hud.toggle());
        context.getInput().pressKey(InputConstants.getKey("key.keyboard.2").getValue());
        context.waitTicks(3);
        shoot(context, out, instrument.id() + "_third");
        context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        context.runOnClient(mc -> mc.gui.hud.toggle());
        check(context.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot()) == slot, "a note key changed the held slot");
        context.runOnClient(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        context.waitTicks(3);
        check(context.computeOnClient(mc -> Playing.instrument() == null), instrument.id() + " does not stop");
    }

    static void shoot(ClientGameTestContext context, Path out, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(out));
    }

    static void check(boolean passed, String problem) {
        if (!passed) {
            throw new AssertionError(problem);
        }
    }
}
