package za.co.neroland.neronotes.forge;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
//? if >=1.21.6 {
import net.minecraftforge.eventbus.api.bus.BusGroup;
//?} else {
/*import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
*///?}
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.client.NotesClient;

/**
 * Forge client-only bootstrap. Kept as a separate class so
 * {@code client/ClientPlaybackEngine} (which references
 * {@code net.minecraft.client.*}) is only class-loaded behind the
 * {@code FMLEnvironment.dist} guard in {@link NeroNotesForge} — never on a
 * dedicated server.
 */
public final class NeroNotesForgeClient {

    private NeroNotesForgeClient() {
    }

    /**
     * Install the Stage 3 synchronised playback engine and the Stage 5
     * sequencer sink as the payload sinks, and register the menu screens once
     * the registries exist (client setup — menu types are not registered yet
     * at mod construction).
     */
    //? if >=1.21.6 {
    public static void install(BusGroup modBusGroup) {
    //?} else {
    /*public static void install(IEventBus modBusGroup) {
    *///?}
        NotesClient.install();
        //? if >=1.21.6 {
        FMLClientSetupEvent.getBus(modBusGroup).addListener(NeroNotesForgeClient::onClientSetup);
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(NeroNotesForgeClient::onLoggingOut);
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> NotesClient.tick());
        //?} else {
        /*modBusGroup.addListener(NeroNotesForgeClient::onClientSetup);
        MinecraftForge.EVENT_BUS.addListener(NeroNotesForgeClient::onLoggingOut);
        modBusGroup.addListener(NeroNotesForgeClient::onKeys);
        *///?}
        // Separate blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
        //? if >=1.20.4 <1.21.6 {
        /*MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> NotesClient.tick());
        *///?} else if <1.20.4 {
        /*// Before 1.20.4 (Forge 49.0) the client tick is one event with a phase.
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                NotesClient.tick();
            }
        });
        *///?}
        //? if >=1.21.9 {
        RegisterKeyMappingsEvent.BUS.addListener(NeroNotesForgeClient::onKeys);
        //?} else if >=1.21.6 {
        /*RegisterKeyMappingsEvent.getBus(modBusGroup).addListener(NeroNotesForgeClient::onKeys);
        *///?}
        hud(modBusGroup);
    }

    private static void onKeys(RegisterKeyMappingsEvent event) {
        NotesClient.keys().forEach(event::register);
    }

    // The overlay event has moved between Forge builds of one Minecraft version; without it the keys still play.
    //? if >=1.21.6 {
    private static void hud(BusGroup modBusGroup) {
    //?} else {
    /*private static void hud(IEventBus modBusGroup) {
    *///?}
        try {
            Class.forName(ForgePlayHud.EVENT_CLASS, false, NeroNotesForgeClient.class.getClassLoader());
            ForgePlayHud.register(modBusGroup);
        } catch (ClassNotFoundException | LinkageError missing) {
            NeroNotesCommon.LOGGER.warn("[NeroNotes] this Forge build has no HUD layer event; the playing panel is off");
        }
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> NotesClient.screens(new NotesClient.Screens() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                    MenuScreens.ScreenConstructor<M, S> constructor) {
                //? if >=26.4 {
                registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                        net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
                //?} else {
                /*MenuScreens.register(type, constructor);
                *///?}
            }
        }));
    }

    //? if >=26.4 {
    // 26.4 keeps screens/renderers in client registries. Forge 26.4 freezes them before mods load and fires no
    // register event for them, so each registry is opened just long enough to add this mod's entries.
    @SuppressWarnings("unchecked")
    private static <T> void registerClient(net.minecraft.core.Registry<T> registry,
            net.minecraft.resources.Identifier id, T value) {
        net.minecraft.core.MappedRegistry<T> mapped = (net.minecraft.core.MappedRegistry<T>) registry;
        synchronized (mapped) {
            mapped.unfreeze();
            try {
                net.minecraft.core.Registry.register(mapped, id, value);
            } finally {
                mapped.freeze();
            }
        }
    }
    //?}

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        NotesClient.clear();
    }
}
