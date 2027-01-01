package za.co.neroland.neronotes.neoforge;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//? if >=26.4 {
//?} else if >=1.20.5 {
/*import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?} else {
/*import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
*///?}
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.client.NotesClient;

/**
 * NeoForge client-only entry point: constructed on the physical client only
 * ({@code dist = Dist.CLIENT}), so client classes never load on a dedicated
 * server. Installs the Stage 3 synchronised playback engine and the Stage 5
 * sequencer sink as the payload sinks, and registers the menu screens.
 */
//? if >=1.20.6 {
@Mod(value = NeroNotesCommon.MOD_ID, dist = Dist.CLIENT)
//?}
public final class NeroNotesNeoForgeClient {

    public NeroNotesNeoForgeClient(IEventBus modEventBus) {
        NotesClient.install();
        //? if >=1.20.5 {
        modEventBus.addListener(NeroNotesNeoForgeClient::onRegisterScreens);
        NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> NotesClient.tick());
        //?} else {
        /*modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(NeroNotesNeoForgeClient::onRegisterScreens));
        // Before 1.20.5 the client tick is one event with a phase.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ClientTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                NotesClient.tick();
            }
        });
        *///?}
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> NotesClient.keys().forEach(event::register));
        //? if >=26.4 {
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterHudLayersEvent event) ->
                event.registerAboveAll(NotesClient.HUD_ID, graphics -> NotesClient.renderHud(graphics)));
        //?} else if >=1.20.5 {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) ->
                event.registerAboveAll(NotesClient.HUD_ID, (graphics, delta) -> NotesClient.renderHud(graphics)));
        *///?} else {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(NotesClient.HUD_ID.getPath(),
                        (gui, graphics, partialTick, width, height) -> NotesClient.renderHud(graphics)));
        *///?}
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> NotesClient.clear());
    }

    //? if >=26.4 {
    // 26.4 keeps menu screens in a client registry, filled through RegisterEvent.
    private static void onRegisterScreens(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, helper ->
                NotesClient.screens(new NotesClient.Screens() {
                    @Override
                    public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                            MenuScreens.ScreenConstructor<M, S> constructor) {
                        helper.register(net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
                    }
                }));
    }
    //?} else if >=1.20.5 {
    /*private static void onRegisterScreens(RegisterMenuScreensEvent event) {
        NotesClient.screens(new NotesClient.Screens() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                    MenuScreens.ScreenConstructor<M, S> constructor) {
                event.register(type, constructor);
            }
        });
    }
    *///?} else {
    /*private static void onRegisterScreens() {
        NotesClient.screens(new NotesClient.Screens() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                    MenuScreens.ScreenConstructor<M, S> constructor) {
                MenuScreens.register(type, constructor);
            }
        });
    }
    *///?}
}
