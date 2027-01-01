package za.co.neroland.neronotes.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.client.NotesClient;
import za.co.neroland.neronotes.network.NotesNetwork;

/** Fabric client entry point for NeroNotes. */
public final class NeroNotesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NeroNotesCommon.LOGGER.info("[NeroNotes] Fabric client bootstrap");
        // Clientbound receivers for the neronotes:main payloads. Fabric play
        // payload handlers already run on the client main thread.
        for (NotesNetwork.ClientboundPayloadSpec<?> spec : NotesNetwork.clientboundPayloads()) {
            registerReceiver(spec);
        }
        NotesClient.install();
        // Registries are populated eagerly on Fabric, so the menu types resolve here.
        NotesClient.screens(new NotesClient.Screens() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                    MenuScreens.ScreenConstructor<M, S> constructor) {
                //? if >=26.4 {
                menuScreen(type, constructor);
                //?} else {
                /*MenuScreens.register(type, constructor);
                *///?}
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> NotesClient.tick());
        //? if >=26.1 {
        NotesClient.keys().forEach(net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper::registerKeyMapping);
        //?} else {
        /*NotesClient.keys().forEach(net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper::registerKeyBinding);
        *///?}
        //? if >=26.4 {
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(NotesClient.HUD_ID,
                graphics -> NotesClient.renderHud(graphics));
        //?} else if >=1.21.6 {
        /*net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(NotesClient.HUD_ID,
                (graphics, delta) -> NotesClient.renderHud(graphics));
        *///?} else {
        /*net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(
                (graphics, delta) -> NotesClient.renderHud(graphics));
        *///?}
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> NotesClient.clear());
    }

    private static <T extends CustomPacketPayload> void registerReceiver(
            NotesNetwork.ClientboundPayloadSpec<T> spec) {
        //? if >=1.20.5 {
        ClientPlayNetworking.registerGlobalReceiver(spec.type(),
                (payload, context) -> spec.handler().accept(payload));
        //?} else {
        /*ClientPlayNetworking.registerGlobalReceiver(spec.type().id(), (client, handler, buffer, sender) -> {
            T payload = spec.codec().decode(buffer);
            client.execute(() -> spec.handler().accept(payload));
        });
        *///?}
    }
    //? if >=26.4 {

    // 26.4 keeps menu screens in a client registry; Fabric leaves it open until mod initialisation ends.
    private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>>
            void menuScreen(MenuType<M> type, MenuScreens.ScreenConstructor<M,
                    U> constructor) {
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN,
                        net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type)),
                constructor);
    }
    //?}
}
