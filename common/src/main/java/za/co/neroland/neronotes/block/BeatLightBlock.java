package za.co.neroland.neronotes.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neronotes.band.Song;
import za.co.neroland.neronotes.block.entity.BeatLightBlockEntity;

/**
 * A stage lamp. Each client flashes the lamps around it by itself, in time with what it hears, so {@link #LIT} is
 * never true on the server.
 */
public class BeatLightBlock extends Block implements EntityBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
    /** 0 is the beat, anything else the number of a part. */
    public static final IntegerProperty FOLLOW = IntegerProperty.create("follow", 0, Song.PARTS);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape UP = Block.box(3, 0, 3, 13, 10, 13);
    private static final VoxelShape DOWN = Block.box(3, 6, 3, 13, 16, 13);
    private static final VoxelShape NORTH = Block.box(3, 3, 6, 13, 13, 16);
    private static final VoxelShape SOUTH = Block.box(3, 3, 0, 13, 13, 10);
    private static final VoxelShape WEST = Block.box(6, 3, 3, 16, 13, 13);
    private static final VoxelShape EAST = Block.box(0, 3, 3, 10, 13, 13);

    public BeatLightBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(COLOR, DyeColor.CYAN)
                .setValue(FOLLOW, 0).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COLOR, FOLLOW, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> UP;
            case DOWN -> DOWN;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BeatLightBlockEntity(pos, state);
    }

    private static InteractionResult follow(BlockState state, Level level, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer serverPlayer && player.mayBuild()) {
            int next = (state.getValue(FOLLOW) + 1) % (Song.PARTS + 1);
            level.setBlock(pos, state.setValue(FOLLOW, next).setValue(LIT, false), Block.UPDATE_ALL);
            serverPlayer.sendSystemMessage(next == 0 ? Component.translatable("neronotes.beat_light.beat")
                    : Component.translatable("neronotes.beat_light.part", next), true);
        }
        return InteractionResult.SUCCESS;
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return follow(state, level, pos, player);
    }
    //?}

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        DyeColor colour = dye(stack);
        if (colour == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            paint(state, level, pos, player, stack, colour);
        }
        return InteractionResult.SUCCESS;
    }
    //?} else if >=1.20.5 {
    /*// Before 1.21.2 a use with an item answers an ItemInteractionResult.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        DyeColor colour = dye(stack);
        if (colour == null) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            paint(state, level, pos, player, stack, colour);
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?} else {
    /*// Before 1.20.5 a block has one use method, with the item in the hand.
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        DyeColor colour = dye(stack);
        if (colour == null) {
            return follow(state, level, pos, player);
        }
        if (!level.isClientSide()) {
            paint(state, level, pos, player, stack, colour);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}

    private static @Nullable DyeColor dye(ItemStack stack) {
        //? if >=26.1 {
        return stack.get(net.minecraft.core.component.DataComponents.DYE);
        //?} else {
        /*// Before 26.1 the colour is the dye item's own.
        return stack.getItem() instanceof net.minecraft.world.item.DyeItem dye ? dye.getDyeColor() : null;
        *///?}
    }

    private static void paint(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack,
            DyeColor colour) {
        if (state.getValue(COLOR) == colour) {
            return;
        }
        level.setBlock(pos, state.setValue(COLOR, colour), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }
}
