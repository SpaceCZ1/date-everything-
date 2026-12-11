package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Zero-G Monocrystal (docs/31): fragile quartz-like clusters that only form in vacuum, lining hollow asteroids. A cluster grows
 * out of the block behind it and breaks without it. Mined, it gives shards (silk touch: the cluster). Brought down into gravity
 * and placed, it fractures within seconds, leaving a single shard.
 */
public class MonocrystalClusterBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final VoxelShape UP = Block.box(3, 0, 3, 13, 9, 13), DOWN = Block.box(3, 7, 3, 13, 16, 13), NORTH = Block.box(3, 3, 7, 13, 13, 16),
            SOUTH = Block.box(3, 3, 0, 13, 13, 9), EAST = Block.box(0, 3, 3, 9, 13, 13), WEST = Block.box(7, 3, 3, 16, 13, 13);
    /** Ticks a cluster lasts in gravity. */
    public static final int FRACTURE_TICKS = 60;

    public MonocrystalClusterBlock(Properties p) {
        super(p);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return switch (s.getValue(FACING)) {
            case UP -> UP;
            case DOWN -> DOWN;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getClickedFace());
    }

    /** It grows out of the block behind it. */
    @Override
    protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        Direction d = s.getValue(FACING);
        BlockPos behind = p.relative(d.getOpposite());
        return l.getBlockState(behind).isFaceSturdy(l, behind, d);
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) {
        return d == s.getValue(FACING).getOpposite() && !s.canSurvive(l, p) ? Blocks.AIR.defaultBlockState() : s;
    }

    /** Placed anywhere but orbit: it fractures soon. */
    @Override
    protected void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide() && !old.is(this) && !OrbitService.inOrbit(level)) level.scheduleTick(pos, this, FRACTURE_TICKS);
    }

    @Override
    protected void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource random) {
        if (OrbitService.inOrbit(level)) return;
        level.removeBlock(pos, false);
        Block.popResource(level, pos, new ItemStack(DateALiveMod.MONOCRYSTAL_SHARD.get()));
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 1.6F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.02);
    }
}
