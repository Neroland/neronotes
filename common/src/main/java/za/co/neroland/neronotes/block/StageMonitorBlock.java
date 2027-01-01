package za.co.neroland.neronotes.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.neronotes.band.Song;
import za.co.neroland.neronotes.band.Stage;
import za.co.neroland.neronotes.band.Stages;
import za.co.neroland.neronotes.block.entity.StageDeskBlockEntity;

/** A floor wedge that marks where a part is played. Using it takes that part at the nearest Stage Desk. */
public class StageMonitorBlock extends Block {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 1, Song.PARTS);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 9, 15);

    public StageMonitorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hitResult) {
    *///?}
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            if (player.mayBuild()) {
                int part = state.getValue(PART) % Song.PARTS + 1;
                level.setBlock(pos, state.setValue(PART, part), Block.UPDATE_ALL);
                serverPlayer.sendSystemMessage(Component.translatable("neronotes.stage.monitor_part", part), true);
            }
            return InteractionResult.SUCCESS;
        }
        StageDeskBlockEntity desk = Stages.desk(serverLevel, pos, Stage.REACH);
        String refused = desk == null ? "neronotes.stage.no_desk" : take(desk, serverPlayer, state.getValue(PART) - 1);
        if (refused != null) {
            serverPlayer.sendSystemMessage(Component.translatable(refused), true);
        }
        return InteractionResult.SUCCESS;
    }

    private static @Nullable String take(StageDeskBlockEntity desk, ServerPlayer player, int part) {
        Stage stage = desk.stage();
        String refused = stage.take(player, part);
        if (refused == null) {
            player.sendSystemMessage(stage.part(player.getUUID()) == part
                    ? Component.translatable("neronotes.stage.took_part", part + 1)
                    : Component.translatable("neronotes.stage.gave_part", part + 1), true);
        }
        return refused;
    }
}
