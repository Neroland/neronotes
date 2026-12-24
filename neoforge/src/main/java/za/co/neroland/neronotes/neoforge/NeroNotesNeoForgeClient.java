package za.co.neroland.neronotes.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
//? if >=26.4 {
//?} else if >=1.20.5 {
/*import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?} else {
/*import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
*///?}
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.client.ClientExchangerState;
import za.co.neroland.neronotes.client.ClientPlaybackEngine;
import za.co.neroland.neronotes.client.ClientSequencerState;
import za.co.neroland.neronotes.client.DiskExchangerScreen;
import za.co.neroland.neronotes.client.DiskPressScreen;
import za.co.neroland.neronotes.client.SequencerScreen;
import za.co.neroland.neronotes.menu.NeroNotesMenus;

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
        ClientPlaybackEngine.install();
        ClientSequencerState.install();
        ClientExchangerState.install();
        //? if >=1.20.5 {
        modEventBus.addListener(NeroNotesNeoForgeClient::onRegisterScreens);
        //?} else {
        /*modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(NeroNotesNeoForgeClient::onRegisterScreens));
        *///?}
        // Leaving a world: drop every client-side cache (playheads, sequencer
        // session, exchanger page) so nothing from one world leaks into the next.
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            ClientPlaybackEngine.clearClientState();
            ClientSequencerState.clear();
            ClientExchangerState.clear();
        });
    }

    //? if >=26.4 {
    // 26.4 keeps menu screens in a client registry, filled through RegisterEvent.
    private static void onRegisterScreens(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, helper -> {
            screen(helper, NeroNotesMenus.SEQUENCER.get(), SequencerScreen::new);
            screen(helper, NeroNotesMenus.DISK_PRESS.get(), DiskPressScreen::new);
            screen(helper, NeroNotesMenus.DISK_EXCHANGER.get(), DiskExchangerScreen::new);
        });
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void screen(net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> helper,
                    net.minecraft.world.inventory.MenuType<M> type,
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> constructor) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
    }
    //?} else if >=1.20.5 {
    /*private static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(NeroNotesMenus.SEQUENCER.get(), SequencerScreen::new);
        event.register(NeroNotesMenus.DISK_PRESS.get(), DiskPressScreen::new);
        event.register(NeroNotesMenus.DISK_EXCHANGER.get(), DiskExchangerScreen::new);
    }
    *///?} else {
    /*private static void onRegisterScreens() {
        net.minecraft.client.gui.screens.MenuScreens.register(NeroNotesMenus.SEQUENCER.get(), SequencerScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(NeroNotesMenus.DISK_PRESS.get(), DiskPressScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(NeroNotesMenus.DISK_EXCHANGER.get(), DiskExchangerScreen::new);
    }
    *///?}
}
