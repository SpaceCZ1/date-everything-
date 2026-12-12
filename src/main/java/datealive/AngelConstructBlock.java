package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What an Angel builds for a while (docs/30): Zadkiel's ice bridges, the steps of Sandalphon's and Nahemah's thrones, Metatron's
 * light orbs. It drops nothing, breaks at a touch, and fades when its time is up (a scheduled tick); if it was built over water,
 * the water comes back.
 */
public class AngelConstructBlock extends Block {
    public enum Look implements StringRepresentable {
        ICE("ice"), THRONE("throne"), DARK_THRONE("dark_throne"), LIGHT("light");

        private final String id;

        Look(String id) { this.id = id; }

        @Override
        public String getSerializedName() { return id; }
    }

    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);
    /** Built over water: the water comes back when it fades. */
    public static final BooleanProperty OVER_WATER = BooleanProperty.create("over_water");
    private static final VoxelShape ORB = Block.box(5, 5, 5, 11, 11, 11);

    public AngelConstructBlock(Properties p) {
        super(p);
        registerDefaultState(this.stateDefinition.any().setValue(LOOK, Look.ICE).setValue(OVER_WATER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LOOK, OVER_WATER);
    }

    /** How bright each look glows (the light orbs fully). */
    public static int light(BlockState s) {
        return switch (s.getValue(LOOK)) {
            case LIGHT -> 15;
            case THRONE, DARK_THRONE -> 4;
            case ICE -> 0;
        };
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return s.getValue(LOOK) == Look.LIGHT ? ORB : Shapes.block();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return s.getValue(LOOK) == Look.LIGHT ? Shapes.empty() : Shapes.block();
    }

    /** Builds one at {@code pos} (over water if water's there) that fades after {@code seconds} (0: it stays). */
    public static void build(Level level, BlockPos pos, Look look, int seconds) {
        FluidState f = level.getFluidState(pos);
        boolean water = f.is(FluidTags.WATER) && f.isSource();
        Block b = DateALiveMod.ANGEL_CONSTRUCT.get();
        level.setBlock(pos, b.defaultBlockState().setValue(LOOK, look).setValue(OVER_WATER, water), 3);
        if (seconds > 0) level.scheduleTick(pos, b, seconds * 20);
    }

    @Override
    protected void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource random) {
        fade(level, pos, s);
    }

    /** It's gone: water back if it was over water, else air. */
    public static void fade(Level level, BlockPos pos, BlockState s) {
        if (!(s.getBlock() instanceof AngelConstructBlock)) return;
        level.setBlock(pos, s.getValue(OVER_WATER) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(s.getValue(LOOK) == Look.ICE ? ParticleTypes.SNOWFLAKE : ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    3, 0.3, 0.3, 0.3, 0.01);
        }
    }

    /** Broken by hand over water: the water comes back, as when ice is broken. */
    @Override
    public void playerDestroy(Level level, net.minecraft.world.entity.player.Player player, BlockPos pos, BlockState s, net.minecraft.world.level.block.entity.BlockEntity be,
                              net.minecraft.world.item.ItemStack tool) {
        super.playerDestroy(level, player, pos, s, be, tool);
        if (!level.isClientSide() && s.getValue(OVER_WATER)) level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
        if (s.getValue(LOOK) == Look.LIGHT && r.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.4, pos.getY() + 0.5, pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.4,
                    0, 0.01, 0);
        }
    }
}
