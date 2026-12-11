package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Blank Ritual: a circle drawn on the ground. Put full Reiryoku Containers on the 8 spots two blocks out (the config says how
 * many it needs), then use a Spirit Formula on it to start a spacequake (SpacequakeRitual). Right-click with anything else: how it
 * stands, with the spots marked. ACTIVE while its spacequake is coming; breaking it then calls the spacequake off.
 */
public class BlankRitualBlock extends Block {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public BlankRitualBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    public static int light(BlockState state) {
        return state.getValue(ACTIVE) ? 12 : 3;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** A Spirit Formula starts it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof SpiritFormulaItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide() && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) SpacequakeRitual.start(sl, pos, sp, stack);
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) SpacequakeRitual.describe(sl, pos, sp);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.1, z = pos.getZ() + 0.5;
        if (state.getValue(ACTIVE)) {
            for (int i = 0; i < 4; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 0.4 + random.nextDouble() * 2.2;
                level.addParticle(ParticleTypes.REVERSE_PORTAL, x + Math.cos(a) * r, y, z + Math.sin(a) * r, 0, 0.08 + random.nextDouble() * 0.1, 0);
            }
            if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.WITCH, x, y + 0.3, z, 0, 0.05, 0);
        } else if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ENCHANT, x + (random.nextDouble() - 0.5), y + 0.6, z + (random.nextDouble() - 0.5), 0, -0.3, 0);
        }
    }

    // broken while its spacequake is coming: called off
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && state.getValue(ACTIVE)) SpacequakeRitual.collapse(level, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
