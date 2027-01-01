package za.co.neroland.neronotes.gallery;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;

import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neronotes.band.Stage;
import za.co.neroland.neronotes.band.StageMode;
import za.co.neroland.neronotes.client.play.StageClient;
import za.co.neroland.neronotes.command.GalleryDemoScore;
import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.item.CustomDiskItem;
import za.co.neroland.neronotes.item.DiskContents;
import za.co.neroland.neronotes.item.NeroNotesItems;
import za.co.neroland.neronotes.voice.VoiceFamily;

/**
 * DEV ONLY: two real games on one server, the second over a slow line ({@code tools/duo_bands.py} starts both and puts the
 * delay in between). Each writes down what it hears and when, so the script can tell whether the two stay together.
 */
@SuppressWarnings("UnstableApiUsage")
final class DuoScript {

    private static final Path ROOM = Path.of(System.getProperty("java.io.tmpdir"), "neronotes-duo");
    private static final String PORT = "25599";

    private static PrintStream log;

    private DuoScript() {
    }

    static void run(ClientGameTestContext context, boolean host) {
        try {
            Files.createDirectories(ROOM);
            log = new PrintStream(ROOM.resolve(host ? "host.log" : "guest.log").toFile());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        context.runOnClient(mc -> mc.getSoundManager().addListener((sound, event, range, loaded) -> {
            if (sound.getIdentifier().getNamespace().equals("neronotes")) {
                say("sound " + sound.getIdentifier().getPath() + " " + sound.getPitch() + " " + sound.getVolume());
            }
        }));
        if (host) {
            host(context);
        } else {
            guest(context);
        }
        log.close();
    }

    private static void host(ClientGameTestContext context) {
        Properties properties = new Properties();
        properties.setProperty("server-port", PORT);
        properties.setProperty("online-mode", "false");
        properties.setProperty("level-type", "minecraft:flat");
        properties.setProperty("spawn-protection", "0");
        properties.setProperty("white-list", "false");
        properties.setProperty("max-players", "4");
        try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties);
                var connection = server.connect()) {
            mark("up");
            for (int i = 0; i < 1200 && server.computeOnServer(s -> s.getPlayerCount()) < 2; i++) {
                context.waitTicks(1);
            }
            context.waitTicks(60);
            BlockPos desk = server.computeOnServer(DuoScript::build);
            context.waitTicks(40);
            say("phase song");
            server.runOnServer(s -> start(s, desk, StageMode.SONG, true));
            play(context, 220, false, -1);
            mark("jam");
            say("phase jam");
            server.runOnServer(s -> start(s, desk, StageMode.JAM, true));
            play(context, 200, false, 0);
            mark("listen");
            say("phase listen");
            server.runOnServer(s -> start(s, desk, StageMode.SONG, false));
            play(context, 220, false, -1);
            mark("end");
            context.waitTicks(60);
        }
    }

    private static void guest(ClientGameTestContext context) {
        await(context, "up");
        context.runOnClient(mc -> {
            String address = System.getProperty("neroland.duo", "127.0.0.1:25598");
            ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address),
                    new ServerData("duo", address, ServerData.Type.OTHER), false, null);
        });
        say("phase song");
        for (int i = 0; i < 2400 && !context.computeOnClient(mc -> StageClient.own() != null && StageClient.own().playing()); i++) {
            context.waitTicks(1);
        }
        play(context, 200, true, -1);
        await(context, "jam");
        say("phase jam");
        play(context, 190, true, 4);
        await(context, "listen");
        say("phase listen");
        await(context, "end");
    }

    /** Hits what is due (the guest leaves every fourth out), or taps one lane on every second beat. */
    private static void play(ClientGameTestContext context, int ticks, boolean skips, int tap) {
        Set<Integer> struck = new HashSet<>();
        long last = Long.MIN_VALUE;
        for (int tick = 0; tick < ticks; tick++) {
            int lane = tap < 0 ? context.computeOnClient(mc -> StageScript.due(struck)) : -1;
            boolean hit = lane >= 0 && !(skips && struck.size() % 4 == 0);
            if (tap >= 0) {
                long beat = context.computeOnClient(mc -> StageClient.own() == null || !StageClient.own().playing() ? -1L
                        : (long) Math.floor(StageClient.own().now() / StageClient.own().beatMs()));
                hit = beat >= 4 && beat % 2 == 0 && beat != last;
                last = beat;
                lane = tap;
            }
            if (hit) {
                say("press " + lane);
                context.getInput().pressKey(InputConstants.getKey("key.keyboard." + (lane + 1)).getValue());
            }
            if (tick % 10 == 0) {
                context.runOnClient(mc -> {
                    if (StageClient.own() != null) {
                        say("clock " + StageClient.own().now());
                    }
                });
            }
            context.waitTicks(1);
        }
        context.runOnClient(mc -> {
            if (StageClient.own() != null) {
                var tally = StageClient.own().tally();
                say("tally " + tally.hits() + "/" + tally.gems() + " " + tally.percent() + "%");
            }
        });
    }

    private static BlockPos build(MinecraftServer server) {
        ServerPlayer first = server.getPlayerList().getPlayers().get(0);
        BlockPos at = first.blockPosition();
        BlockPos desk = at.offset(0, 0, 4);
        var source = server.createCommandSourceStack();
        server.getCommands().performPrefixedCommand(source, "setblock %d %d %d neronotes:stage_desk".formatted(
                desk.getX(), desk.getY(), desk.getZ()));
        StageScript.desk(server.overworld(), desk).disks().setItem(0, CustomDiskItem.createStack(NeroNotesItems.CUSTOM_DISK.get(),
                new DiskContents(GalleryDemoScore.build(), "Test Song", new UUID(0, 1), "", true, VoiceFamily.PERCUSSION.id())));
        server.getCommands().performPrefixedCommand(source, "tp @a %d %d %d".formatted(at.getX(), at.getY(), at.getZ()));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Instrument instrument = player == first ? Instrument.PLASMA_DRUMS : Instrument.VOID_BASS;
            server.getCommands().performPrefixedCommand(source, "item replace entity " + player.getScoreboardName()
                    + " weapon.mainhand with neronotes:" + instrument.id());
        }
        return desk;
    }

    private static void start(MinecraftServer server, BlockPos pos, StageMode mode, boolean together) {
        var desk = StageScript.desk(server.overworld(), pos);
        Stage stage = desk.stage();
        stage.stop();
        desk.mode(mode);
        int part = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (part > 0 && !together) {
                stage.leave(player.getUUID());
                continue;
            }
            say("join " + stage.join(player) + " take " + stage.take(player, part++));
        }
        say("start " + stage.start());
    }

    private static synchronized void say(String line) {
        log.println(System.currentTimeMillis() + " " + line);
    }

    private static void mark(String name) {
        try {
            Files.writeString(ROOM.resolve(name), "");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void await(ClientGameTestContext context, String name) {
        for (int i = 0; i < 6000 && !Files.exists(ROOM.resolve(name)); i++) {
            context.waitTicks(1);
        }
    }
}
