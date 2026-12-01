package za.co.neroland.neronotes.neoforge;

//? if >=1.20.3 {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;
import za.co.neroland.neronotes.block.entity.NeroNotesBlockEntities;

/**
 * NeoForge capability wiring: expose the Harmonic Gate's energy buffer on
 * Core's shared {@code nerolandcore:energy} {@code BlockCapability} so any
 * Nero machine — and, via Core's standard-FE fallback, any Forge Energy
 * source such as Energized Power — can charge it.
 */
public final class NeoForgeCapabilities {

    private NeoForgeCapabilities() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NeoForgeCapabilities::onRegisterCapabilities);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                NeoForgeEnergyLookup.ENERGY,
                NeroNotesBlockEntities.HARMONIC_GATE.get(),
                (gate, side) -> gate.getEnergy());
    }
}
//?} else {
/*import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.capabilities.Capability;
import net.neoforged.neoforge.common.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.common.util.LazyOptional;
import net.neoforged.neoforge.event.AttachCapabilitiesEvent;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.machine.AbstractMachineBlockEntity;
import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;
import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.block.entity.NeroNotesBlockEntities;

// NeoForge 20.2: the Forge-style attach system (before the 20.3 capability rework). The Harmonic Gate answers
// Core's energy capability.
public final class NeoForgeCapabilities {

    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, "energy");

    private NeoForgeCapabilities() {
    }

    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addGenericListener(BlockEntity.class, NeoForgeCapabilities::attach);
    }

    private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        if (event.getObject().getType() == NeroNotesBlockEntities.HARMONIC_GATE.get()
                && event.getObject() instanceof AbstractMachineBlockEntity gate) {
            LazyOptional<?> energy = LazyOptional.of(gate::getEnergy);
            event.addCapability(ID, new ICapabilityProvider() {
                @Override
                public <C> LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
                    return cap == NeoForgeEnergyLookup.ENERGY ? energy.cast() : LazyOptional.empty();
                }
            });
            event.addListener(energy::invalidate);
        }
    }
}
*///?}
