package za.co.neroland.neronotes.item;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.voice.VoiceFamily;

/**
 * The dedicated <strong>NeroNotes</strong> creative tab — init step 6. All
 * NeroNotes items moved here from Core's shared Neroland tab (owner request
 * after the first gallery run): the music kit is its own themed set and reads
 * better as its own tab than folded into the ecosystem catch-all.
 *
 * <p>Registered cross-loader via Core's {@link RegistrationProvider} over the
 * vanilla {@code CREATIVE_MODE_TAB} registry, exactly like Core's own
 * {@code CoreCreativeTab}: a plain-vanilla tab populated by
 * {@code displayItems}, which behaves identically on Fabric, Forge and
 * NeoForge. Note vanilla's {@code CreativeModeTab.builder} takes
 * {@code (Row, column)} — the no-arg overload is a NeoForge-only extension,
 * so common code must not use it.</p>
 *
 * <p>Contents, in progression order: the seven Resonant Blocks (family
 * order), the Resonator, the Harmonic Gate, the Soundforge furniture
 * (transport lectern, pattern wall, voice pedestal, Disk Press, publish
 * lectern), the overworld Disk Exchanger, then the disks (blank, custom).</p>
 */
public final class NeroNotesCreativeTab {

    public static final RegistrationProvider<CreativeModeTab> TABS =
            RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, NeroNotesCommon.MOD_ID);

    public static final RegistryEntry<CreativeModeTab> NERONOTES = TABS.register("neronotes",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.neronotes"))
                    .icon(() -> {
                        ItemLike icon = resolve(() -> NeroNotesItems.RESONATOR.get());
                        return icon != null ? new ItemStack(icon) : ItemStack.EMPTY;
                    })
                    .displayItems((params, output) -> {
                        for (VoiceFamily family : VoiceFamily.values()) {
                            accept(output, () -> NeroNotesItems.RESONANT_BLOCK_ITEMS.get(family).get());
                        }
                        accept(output, () -> NeroNotesItems.RESONATOR.get());
                        accept(output, () -> NeroNotesItems.STAGE_DESK.get());
                        accept(output, () -> NeroNotesItems.STAGE_MONITOR.get());
                        accept(output, () -> NeroNotesItems.BEAT_LIGHT.get());
                        accept(output, () -> NeroNotesItems.CUE_BOX.get());
                        accept(output, () -> NeroNotesItems.HARMONIC_GATE.get());
                        accept(output, () -> NeroNotesItems.TRANSPORT_LECTERN.get());
                        accept(output, () -> NeroNotesItems.PATTERN_WALL.get());
                        accept(output, () -> NeroNotesItems.VOICE_PEDESTAL.get());
                        accept(output, () -> NeroNotesItems.DISK_PRESS.get());
                        accept(output, () -> NeroNotesItems.PUBLISH_LECTERN.get());
                        accept(output, () -> NeroNotesItems.DISK_EXCHANGER.get());
                        accept(output, () -> NeroNotesItems.BLANK_DISK.get());
                        accept(output, () -> NeroNotesItems.CUSTOM_DISK.get());
                        for (Instrument instrument : Instrument.values()) {
                            accept(output, () -> NeroNotesItems.INSTRUMENTS.get(instrument).get());
                        }
                    })
                    .build());

    /** Logs the "unbound entry skipped" warning once per session, not once per item. */
    private static final AtomicBoolean UNBOUND_LOGGED = new AtomicBoolean();

    private NeroNotesCreativeTab() {
    }

    private static void accept(CreativeModeTab.Output output, Supplier<? extends ItemLike> supplier) {
        ItemLike item = resolve(supplier);
        if (item != null) {
            output.accept(item);
        }
    }

    /**
     * Resolves a tab entry, or returns {@code null} when its registry object is not bound. On Forge a client that
     * joins a server without NeroNotes has every NeroNotes id removed by registry sync, so {@code get()} throws when
     * the tab is built. Skip the entry instead of crashing the creative inventory.
     */
    private static @Nullable ItemLike resolve(Supplier<? extends ItemLike> supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException e) {
            if (UNBOUND_LOGGED.compareAndSet(false, true)) {
                NeroNotesCommon.LOGGER.warn("[NeroNotes] Skipping creative-tab entries that are not registered in"
                        + " this session (is the server running without NeroNotes?)");
            }
            return null;
        }
    }

    /** Class-load hook — step 6 of {@code NeroNotesCommon.init()}, before tabs are built. */
    public static void init() {
        NeroNotesCommon.LOGGER.debug("[NeroNotes] creative tab queued for registration");
    }
}
