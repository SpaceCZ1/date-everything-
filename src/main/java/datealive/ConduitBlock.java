package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * A Reiryoku Conduit: a glowing crystal line with an arm to each side it joins (another conduit, or a block that gives or draws
 * Reiryoku: a Fissure Extractor, a placed Reiryoku Container, a turret). Its network is ReiryokuNet's.
 */
public class ConduitBlock extends Block {
    private final VoxelShape[] shapes = new VoxelShape[64];

    public ConduitBlock(Properties properties) {
        super(properties);
        BlockState s = this.stateDefinition.any();
        for (BooleanProperty p : CableBlock.SIDES.values()) s = s.setValue(p, false);
        this.registerDefaultState(s);
        double lo = 6, hi = 10;
        for (int mask = 0; mask < 64; mask++) {
            VoxelShape shape = Block.box(lo, lo, lo, hi, hi, hi);
            for (Direction d : Direction.values()) {
                if ((mask & (1 << d.ordinal())) == 0) continue;
                shape = Shapes.or(shape, switch (d) {
                    case NORTH -> Block.box(lo, lo, 0, hi, hi, lo);
                    case SOUTH -> Block.box(lo, lo, hi, hi, hi, 16);
                    case WEST -> Block.box(0, lo, lo, lo, hi, hi);
                    case EAST -> Block.box(hi, lo, lo, 16, hi, hi);
                    case DOWN -> Block.box(lo, 0, lo, hi, lo, hi);
                    case UP -> Block.box(lo, hi, lo, hi, 16, hi);
                });
            }
            shapes[mask] = shape;
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CableBlock.NORTH, CableBlock.EAST, CableBlock.SOUTH, CableBlock.WEST, CableBlock.UP, CableBlock.DOWN);
    }

    /** Whether it joins what's on that side. */
    public static boolean connects(LevelAccessor level, BlockPos pos, Direction d) {
        BlockPos at = pos.relative(d);
        if (level.getBlockState(at).getBlock() instanceof ConduitBlock) return true;
        return level.getBlockEntity(at) instanceof ReiryokuNode;
    }

    public BlockState joined(LevelAccessor level, BlockPos pos, BlockState s) {
        for (Map.Entry<Direction, BooleanProperty> e : CableBlock.SIDES.entrySet()) s = s.setValue(e.getValue(), connects(level, pos, e.getKey()));
        return s;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return joined(context.getLevel(), context.getClickedPos(), this.defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        boolean now = connects(level, pos, direction);
        if (now != state.getValue(CableBlock.SIDES.get(direction)) && level instanceof Level l) ReiryokuNet.invalidate(l);
        return state.setValue(CableBlock.SIDES.get(direction), now);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        ReiryokuNet.invalidate(level);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        ReiryokuNet.invalidate(level);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[CableBlock.mask(state)];
    }
}
