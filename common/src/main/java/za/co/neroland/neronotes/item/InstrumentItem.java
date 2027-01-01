package za.co.neroland.neronotes.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.5 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neronotes.instrument.Instrument;
import za.co.neroland.neronotes.network.BandClientHandlers;

/** An instrument. Using it starts and stops playing; the note keys do the rest. */
public class InstrumentItem extends Item {

    private final Instrument instrument;

    public InstrumentItem(Instrument instrument, Item.Properties properties) {
        super(properties);
        this.instrument = instrument;
    }

    public Instrument instrument() {
        return instrument;
    }

    /** The instrument in this stack, or null. */
    public static @Nullable Instrument of(ItemStack stack) {
        return stack.getItem() instanceof InstrumentItem item ? item.instrument : null;
    }

    /** The instrument a player holds in the main hand, or null. */
    public static @Nullable Instrument heldBy(Player player) {
        return of(player.getMainHandItem());
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
    //?} else {
    /*@Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return net.minecraft.world.InteractionResultHolder.pass(player.getItemInHand(hand));
        }
    *///?}
        if (level.isClientSide()) {
            BandClientHandlers.client().use(instrument);
        }
        //? if >=1.21.2 {
        return InteractionResult.CONSUME;
        //?} else {
        /*return net.minecraft.world.InteractionResultHolder.consume(player.getItemInHand(hand));
        *///?}
    }

    //? if >=1.21.5 {
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                java.util.List<Component> tooltipLines, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltipLines, flag);
        Consumer<Component> tooltip = tooltipLines::add;
    *///?}
        tooltip.accept(Component.translatable("neronotes.tooltip.instrument." + instrument.id()).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("neronotes.tooltip.instrument.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
