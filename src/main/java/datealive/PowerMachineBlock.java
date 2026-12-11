package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

import java.util.function.BiFunction;

/**
 * A power block with a block entity (a PowerBlockEntity, or a geyser vent or fluid tank): it ticks on the server, right-click
 * opens its window (or says how it's doing), a bucket fills or empties it if it holds fluids, and what's in it drops when it
 * breaks. Some face the player who placed them; ACTIVE shows it working (its lit textures).
 */
public class PowerMachineBlock extends Block implements EntityBlock {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;
    private final boolean faces;
    private final VoxelShape shape;

    public PowerMachineBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory, boolean faces, VoxelShape shape) {
        super(properties);
        this.factory = factory;
        this.faces = faces;
        this.shape = shape;
        BlockState s = this.stateDefinition.any().setValue(ACTIVE, false);
        if (faces) s = s.setValue(FACING, Direction.NORTH);
        this.registerDefaultState(s);
    }

    public PowerMachineBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory, boolean faces) {
        this(properties, factory, faces, null);
    }

    public boolean faces() {
        return faces;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState s = this.defaultBlockState();
        return faces ? s.setValue(FACING, context.getHorizontalDirection().getOpposite()) : s;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return faces ? state.setValue(FACING, rotation.rotate(state.getValue(FACING))) : state;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return faces ? state.rotate(mirror.getRotation(state.getValue(FACING))) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape != null ? shape : super.getShape(state, level, pos, context);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, p, st, be) -> {
            if (be instanceof PowerBlockEntity pb) pb.serverTick();
            else if (be instanceof GeyserVentBlockEntity vent) vent.serverTick();
            else if (be instanceof FluidTankBlockEntity tank) tank.serverTick();
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof PowerBlockEntity be) {
            if (placer instanceof Player p) be.setOwner(p.getUUID());
            if (be instanceof RtgBlockEntity rtg) rtg.placedFrom(stack);
            be.placed(placer);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof PowerBlockEntity pb) pb.use(sp);
            else if (be instanceof GeyserVentBlockEntity vent) sp.displayClientMessage(net.minecraft.network.chat.Component.literal(vent.statusLine()), true);
            else if (be instanceof FluidTankBlockEntity tank) sp.displayClientMessage(net.minecraft.network.chat.Component.literal(tank.statusLine()), true);
        }
        return InteractionResult.SUCCESS;
    }

    /** A bucket (or anything holding fluid) fills or empties a block that holds fluids. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockEntity be = level.getBlockEntity(pos);
        boolean fluids = be instanceof FluidTankBlockEntity || be instanceof PowerBlockEntity pb && pb.fluidFor(null) != null;
        if (fluids && net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(stack).isPresent()) {
            if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.getDirection())) return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    // what's inside drops when it's broken (before super.onRemove deletes the block entity)
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof PowerBlockEntity pb) pb.broken(level, pos);
            else if (be instanceof GeyserVentBlockEntity vent) vent.broken();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
