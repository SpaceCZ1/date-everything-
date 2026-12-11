package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Spirit Bed: one spirit lives here. Right-click it (as its owner) to choose who lives here and how far she wanders.
 * It counts as a bed for her, so she really lies down in it at night.
 */
public class SpiritBedBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape BODY = Block.box(0, 0, 0, 16, 9, 16);
    /** The bed plus its headboard, on the side it faces (as the model is turned). */
    private static final VoxelShape SHAPE_NORTH = Shapes.or(BODY, Block.box(0, 0, 0, 16, 12, 2));
    private static final VoxelShape SHAPE_EAST = Shapes.or(BODY, Block.box(14, 0, 0, 16, 12, 16));
    private static final VoxelShape SHAPE_SOUTH = Shapes.or(BODY, Block.box(0, 0, 14, 16, 12, 16));
    private static final VoxelShape SHAPE_WEST = Shapes.or(BODY, Block.box(0, 0, 0, 2, 12, 16));

    public SpiritBedBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> SHAPE_EAST;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritBedBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, p, st, be) -> {
            if (be instanceof SpiritBedBlockEntity bed) bed.tick();
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof Player p && level.getBlockEntity(pos) instanceof SpiritBedBlockEntity bed) bed.setOwner(p.getUUID());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof SpiritBedBlockEntity bed) {
            if (bed.owner() == null) bed.setOwner(sp.getUUID());           // an old bed without an owner: whoever uses it first
            if (!sp.getUUID().equals(bed.owner())) {
                sp.displayClientMessage(net.minecraft.network.chat.Component.literal("§cThis is someone else's Spirit Bed."), true);
            } else {
                SpiritHome.openWindow(sp, bed);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * NeoForge's default marks a vanilla bed as occupied (BedBlock.OCCUPIED), a property this block doesn't have: it would
     * crash the moment she lies down. Nothing to mark here.
     */
    @Override
    public void setBedOccupied(BlockState state, Level level, BlockPos pos, LivingEntity sleeper, boolean occupied) {
    }

    /** She can sleep in it (NeoForge asks every block). */
    @Override
    public boolean isBed(BlockState state, BlockGetter level, BlockPos pos, LivingEntity sleeper) {
        return sleeper == null || !(sleeper instanceof Player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof SpiritBedBlockEntity bed) bed.removed();
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
