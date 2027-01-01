package za.co.neroland.neronotes.forge;

//? if >=1.20.5 {
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
//?}
//? if >=1.21.6 {
import net.minecraftforge.eventbus.api.bus.BusGroup;
//?} else {
/*import net.minecraftforge.eventbus.api.IEventBus;
*///?}

import za.co.neroland.neronotes.client.NotesClient;

// The playing panel's HUD layer. Only this class names Forge's overlay event, which the client setup looks for first.
final class ForgePlayHud {

    //? if >=1.20.5 {
    static final String EVENT_CLASS = "net.minecraftforge.client.event.AddGuiOverlayLayersEvent";
    //?} else {
    /*// Before 1.20.5 a HUD overlay is registered through RegisterGuiOverlaysEvent.
    static final String EVENT_CLASS = "net.minecraftforge.client.event.RegisterGuiOverlaysEvent";
    *///?}

    private ForgePlayHud() {
    }

    //? if >=1.21.9 {
    static void register(BusGroup modBusGroup) {
        AddGuiOverlayLayersEvent.BUS.addListener(event -> event.getLayeredDraw().add(NotesClient.HUD_ID,
                (graphics, delta) -> NotesClient.renderHud(graphics)));
    }
    //?} else if >=1.21.6 {
    /*static void register(BusGroup modBusGroup) {
        AddGuiOverlayLayersEvent.getBus(modBusGroup).addListener(event -> event.getLayeredDraw().add(NotesClient.HUD_ID,
                (graphics, delta) -> NotesClient.renderHud(graphics)));
    }
    *///?} else if >=1.20.5 {
    /*static void register(IEventBus modBusGroup) {
        modBusGroup.addListener((AddGuiOverlayLayersEvent event) -> event.getLayeredDraw().add(NotesClient.HUD_ID,
                (graphics, delta) -> NotesClient.renderHud(graphics)));
    }
    *///?} else {
    /*static void register(IEventBus modBusGroup) {
        modBusGroup.addListener((net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(NotesClient.HUD_ID.getPath(),
                        (gui, graphics, partialTick, width, height) -> NotesClient.renderHud(graphics)));
    }
    *///?}
}
