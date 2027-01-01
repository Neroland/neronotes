package za.co.neroland.neronotes.gallery;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.deed.Deeds;
import za.co.neroland.nerolandcore.economy.CurrencyApi;
import za.co.neroland.nerolandcore.economy.CurrencyProvider;
import za.co.neroland.nerolandcore.economy.InMemoryCurrencyProvider;
import za.co.neroland.neronotes.band.Stage;
import za.co.neroland.neronotes.band.StageMode;
import za.co.neroland.neronotes.band.StagePhase;
import za.co.neroland.neronotes.block.entity.StageDeskBlockEntity;
import za.co.neroland.neronotes.client.play.StageClient;
import za.co.neroland.neronotes.command.GalleryDemoScore;
import za.co.neroland.neronotes.config.NeroNotesConfig;
import za.co.neroland.neronotes.integration.NotesDeeds;
import za.co.neroland.neronotes.item.CustomDiskItem;
import za.co.neroland.neronotes.item.DiskContents;
import za.co.neroland.neronotes.item.NeroNotesItems;
import za.co.neroland.neronotes.menu.StageDeskMenu;

/** DEV ONLY: a concert for villagers, who have to come, stay, and go home. */
@SuppressWarnings("UnstableApiUsage")
final class ConcertScript {

    private static final int VILLAGERS = 30;

    private ConcertScript() {
    }

    static void run(ClientGameTestContext context, TestSingleplayerContext world, Path out) {
        AtomicInteger counted = new AtomicInteger();
        Deeds.listen((server, deed) -> {
            if (deed.id().equals(NotesDeeds.CONCERT_GIVEN)) {
                counted.incrementAndGet();
            }
        });
        BlockPos at = context.computeOnClient(mc -> mc.player.blockPosition());
        BlockPos desk = at.offset(0, 0, 4);
        StageScript.command(world, "time set 5000");
        StageScript.command(world, "kill @e[type=!player]");
        StageScript.command(world, "fill %d %d %d %d %d %d black_concrete", at.offset(-6, -1, 1), at.offset(6, -1, 8));
        StageScript.command(world, "fill %d %d %d %d %d %d air", at.offset(-6, 0, -2), at.offset(6, 5, 8));
        StageScript.block(world, desk, "stage_desk[facing=north]");
        for (int i = 0; i < 4; i++) {
            StageScript.block(world, at.offset(3 - 2 * i, 0, 2), "stage_monitor[facing=north,part=" + (i + 1) + "]");
        }
        for (int i = 0; i < VILLAGERS; i++) {
            StageScript.command(world, "summon villager %d %d %d", at.offset(i % 10 * 2 - 9, 0, -12 - i / 10 * 3));
        }
        StageScript.command(world, "tp @a %d %d %d 0 25", at);
        world.getServer().runCommand("item replace entity @a weapon.mainhand with neronotes:"
                + za.co.neroland.neronotes.instrument.Instrument.PLASMA_DRUMS.id());
        context.waitTicks(60);
        world.getServer().runOnServer(server -> {
            StageDeskBlockEntity entity = StageScript.desk(server.overworld(), desk);
            allowTips();
            entity.mode(StageMode.SONG);
            entity.tipped(120);
            for (int i = 0; i < 2; i++) {
                entity.disks().setItem(i, CustomDiskItem.createStack(NeroNotesItems.CUSTOM_DISK.get(),
                        new DiskContents(GalleryDemoScore.build(), "Test Song", UUID.randomUUID(), "", true,
                                za.co.neroland.neronotes.voice.VoiceFamily.PERCUSSION.id())));
            }
        });
        StageScript.use(context, desk);
        context.waitTicks(10);
        StageScript.press(context, StageDeskMenu.BUTTON_JOIN);
        StageScript.press(context, StageDeskMenu.BUTTON_PART);
        StageScript.press(context, StageDeskMenu.BUTTON_CONCERT);
        StageScript.press(context, StageDeskMenu.BUTTON_PLAY);
        context.waitTicks(10);
        BandClientGameTest.shoot(context, out, "concert_desk");
        context.runOnClient(mc -> mc.player.closeContainer());
        StageScript.command(world, "tp @a %d %d %d 180 15", at.offset(0, 0, 3));

        Set<Integer> struck = new HashSet<>();
        int most = 0;
        int applause = 0;
        int highest = 0;
        int near = 0;
        for (int tick = 0; tick < 520; tick++) {
            int lane = context.computeOnClient(mc -> StageScript.due(struck));
            if (lane >= 0) {
                context.getInput().pressKey(InputConstants.getKey("key.keyboard." + (lane + 1)).getValue());
            }
            context.waitTicks(1);
            int[] now = context.computeOnClient(mc -> StageClient.own() == null ? new int[2]
                    : new int[] {StageClient.own().state().listeners(), StageClient.own().state().applause()});
            most = Math.max(most, now[0]);
            applause = Math.max(applause, now[1]);
            if (tick % 20 == 0) {
                near = Math.max(near, world.getServer().computeOnServer(server ->
                        villagers(server.overworld(), desk, 11).size()));
                highest = Math.max(highest, world.getServer().computeOnServer(server -> (int) villagers(server.overworld(), desk, 12)
                        .stream().filter(mob -> mob.getY() > at.getY() + 0.05).count()));
            }
            if (tick % 130 == 120) {
                BandClientGameTest.shoot(context, out, "concert_" + tick);
            }
        }
        System.out.println("[bands] concert: most listeners " + most + ", applause " + applause + ", near " + near
                + ", bobbing at once " + highest);
        // The song runs by the real clock: on a busy computer it may be over already.
        int over = world.getServer().computeOnServer(server -> {
            Stage stage = StageScript.desk(server.overworld(), desk).stage();
            if (stage.phase() == StagePhase.IDLE) {
                return 1;
            }
            stage.stop();
            return 0;
        });
        context.waitTicks(300);
        int left = world.getServer().computeOnServer(server -> villagers(server.overworld(), desk, 11).size());
        System.out.println("[bands] after the concert: near " + left);
        BandClientGameTest.check(most >= 12, "too few listeners came");
        BandClientGameTest.check(left < near / 2, "the listeners did not go home");
        BandClientGameTest.check(counted.get() == over, "only a concert that reaches its end may count");
        toTheEnd(context, world, desk);
        System.out.println("[bands] concerts that counted: " + counted.get());
        BandClientGameTest.check(counted.get() == over + 1, "a concert played to its end did not count once");
    }

    /** One song, played to its end with no hand on the desk. */
    private static void toTheEnd(ClientGameTestContext context, TestSingleplayerContext world, BlockPos desk) {
        world.getServer().runOnServer(server -> {
            StageDeskBlockEntity entity = StageScript.desk(server.overworld(), desk);
            entity.disks().setItem(1, ItemStack.EMPTY);
            BandClientGameTest.check(entity.stage().start() == null, "the second concert did not start");
        });
        Set<Integer> struck = new HashSet<>();
        for (int tick = 0; tick < 1200; tick++) {
            int lane = context.computeOnClient(mc -> StageScript.due(struck));
            if (lane >= 0) {
                context.getInput().pressKey(InputConstants.getKey("key.keyboard." + (lane + 1)).getValue());
            }
            context.waitTicks(1);
            if (world.getServer().computeOnServer(server ->
                    StageScript.desk(server.overworld(), desk).stage().phase() == StagePhase.IDLE)) {
                return;
            }
        }
        throw new AssertionError("the second concert never ended");
    }

    private static List<Mob> villagers(ServerLevel level, BlockPos desk, double within) {
        return level.getEntitiesOfClass(Mob.class, new AABB(desk).inflate(within),
                mob -> mob.distanceToSqr(Vec3.atCenterOf(desk)) < within * within);
    }

    /** A stand-in for NeroEconomy, and a price, so that the desk shows its tip button. */
    private static void allowTips() {
        CurrencyProvider purse = new InMemoryCurrencyProvider();
        CurrencyApi.setProvider((CurrencyProvider) Proxy.newProxyInstance(ConcertScript.class.getClassLoader(),
                new Class<?>[] {CurrencyProvider.class}, (proxy, method, args) -> method.invoke(purse, args)));
        try {
            Field value = NeroNotesConfig.CONCERT_TIP.getClass().getDeclaredField("value");
            value.setAccessible(true);
            value.set(NeroNotesConfig.CONCERT_TIP, 10);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
