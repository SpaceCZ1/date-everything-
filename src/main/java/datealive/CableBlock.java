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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.EnumMap;
import java.util.Map;

/**
 * A cable (Copper, Gold, Superconducting) or a fluid pipe (Fluid Pipe, Reinforced): a thin core with an arm to each side it
 * joins: another cable (or pipe) of its family, or a block that takes or gives power (or fluid). Its network is PowerGrid's;
 * any change around it makes the network be worked out again.
 */
public class CableBlock extends Block {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH, EAST = BlockStateProperties.EAST, SOUTH = BlockStateProperties.SOUTH,
            WEST = BlockStateProperties.WEST, UP = BlockStateProperties.UP, DOWN = BlockStateProperties.DOWN;
    public static final Map<Direction, BooleanProperty> SIDES = new EnumMap<>(Direction.class);

    static {
        SIDES.put(Direction.NORTH, NORTH);
        SIDES.put(Direction.EAST, EAST);
        SIDES.put(Direction.SOUTH, SOUTH);
        SIDES.put(Direction.WEST, WEST);
        SIDES.put(Direction.UP, UP);
        SIDES.put(Direction.DOWN, DOWN);
    }

    public final Power.Line line;
    private final VoxelShape[] shapes = new VoxelShape[64];

    public CableBlock(Properties properties, Power.Line line) {
        super(properties);
        this.line = line;
        BlockState s = this.stateDefinition.any();
        for (BooleanProperty p : SIDES.values()) s = s.setValue(p, false);
        this.registerDefaultState(s);
        double lo = line.fluid ? 4 : 5, hi = 16 - lo;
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
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    /** Whether it joins what's on that side. */
    public boolean connects(LevelAccessor level, BlockPos pos, Direction d) {
        BlockPos at = pos.relative(d);
        BlockState there = level.getBlockState(at);
        if (there.getBlock() instanceof CableBlock other) return line.joins(other.line);
        if (there.isAir() || !(level instanceof Level l)) return false;
        return line.fluid ? l.getCapability(Capabilities.FluidHandler.BLOCK, at, d.getOpposite()) != null
                : l.getCapability(Capabilities.EnergyStorage.BLOCK, at, d.getOpposite()) != null;
    }

    public BlockState joined(LevelAccessor level, BlockPos pos, BlockState s) {
        for (Map.Entry<Direction, BooleanProperty> e : SIDES.entrySet()) s = s.setValue(e.getValue(), connects(level, pos, e.getKey()));
        return s;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return joined(context.getLevel(), context.getClickedPos(), this.defaultBlockState());
    }

    /** A neighbour changed: the side toward it joins it or not; the networks are worked out again only if that changed (a machine
     *  lighting up beside a cable changes nothing). */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        boolean now = connects(level, pos, direction);
        if (now != state.getValue(SIDES.get(direction)) && level instanceof Level l) PowerGrid.invalidate(l);
        return state.setValue(SIDES.get(direction), now);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        PowerGrid.invalidate(level);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        PowerGrid.invalidate(level);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    public static int mask(BlockState s) {
        int m = 0;
        for (Map.Entry<Direction, BooleanProperty> e : SIDES.entrySet()) if (s.getValue(e.getValue())) m |= 1 << e.getKey().ordinal();
        return m;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[mask(state)];
    }
}
