package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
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

import java.util.List;

/**
 * The controller of the Steel Blast Furnace. Place it in the middle of the front face of a 3x3x3 brick cube
 * (see SteelFurnaceShape). Right-click opens it; if the bricks are not right, the wrong spots are marked with particles.
 */
public class SteelFurnaceBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public SteelFurnaceBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // the front faces the player who placed it; the bricks go behind it
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SteelFurnaceBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, p, st, be) -> {
            if (be instanceof SteelFurnaceBlockEntity furnace) furnace.tick();
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SteelFurnaceBlockEntity furnace) {
            List<SteelFurnaceShape.Spot> wrong = furnace.refreshShape();
            if (!wrong.isEmpty()) {
                markWrongSpots((ServerLevel) level, pos, state.getValue(FACING), wrong);
                player.displayClientMessage(Component.literal("§cThe furnace isn't built yet: " + SteelFurnaceShape.problem(wrong)
                        + ". The marked spots are wrong."), true);
                level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, 1.4F);
            }
            player.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new SteelFurnaceMenu(id, inv, furnace, furnace.dataAccess),
                    Component.literal("Steel Blast Furnace")), pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Particles where a brick is missing (or where something has to be cleared away). */
    static void markWrongSpots(ServerLevel level, BlockPos controller, Direction front, List<SteelFurnaceShape.Spot> wrong) {
        for (SteelFurnaceShape.Spot s : wrong) {
            int[] o = SteelFurnaceShape.offset(s, front.getStepX(), front.getStepZ());
            double x = controller.getX() + o[0] + 0.5, y = controller.getY() + o[1] + 0.5, z = controller.getZ() + o[2] + 0.5;
            level.sendParticles(s.need() == SteelFurnaceShape.Need.BRICKS ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.SMOKE,
                    x, y, z, 3, 0.2, 0.2, 0.2, 0);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        // drop what is inside, before super.onRemove deletes the block entity (not when only LIT/FACING changed)
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof SteelFurnaceBlockEntity furnace) {
            furnace.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Flames and smoke at the front while it burns, like a vanilla blast furnace (client side). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.1) {
            level.playLocalSound(x, y, z, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F, false);
        }
        Direction front = state.getValue(FACING);
        double side = random.nextDouble() * 0.6 - 0.3;
        double dx = front.getStepX() * 0.52 + (front.getAxis() == Direction.Axis.Z ? side : 0);
        double dz = front.getStepZ() * 0.52 + (front.getAxis() == Direction.Axis.X ? side : 0);
        double dy = random.nextDouble() * 9.0 / 16.0;
        level.addParticle(ParticleTypes.SMOKE, x + dx, y + dy, z + dz, 0, 0, 0);
        level.addParticle(ParticleTypes.FLAME, x + dx, y + dy, z + dz, 0, 0, 0);
    }
}
