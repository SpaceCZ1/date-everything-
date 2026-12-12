package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * The Formula Lab's console. Place it in the middle of the front face of a 3x3x3 cube of Lab Casing (see FormulaLabShape).
 * Right-click opens it; if the lab isn't right, the wrong spots are marked with particles. ACTIVE while a research runs.
 */
public class FormulaLabConsoleBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public FormulaLabConsoleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // the screen faces the player who placed it; the lab goes behind it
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
        return new FormulaLabConsoleBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, p, st, be) -> {
            if (be instanceof FormulaLabConsoleBlockEntity console) console.tick();
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof FormulaLabConsoleBlockEntity console) {
            List<FormulaLabShape.Spot> wrong = console.refreshShape();
            if (!wrong.isEmpty()) {
                markWrongSpots((ServerLevel) level, pos, state.getValue(FACING), wrong);
                sp.displayClientMessage(Component.literal("§cThe Formula Lab isn't built yet: " + FormulaLabShape.problem(wrong)
                        + ". The marked spots are wrong."), true);
                level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, 1.4F);
            }
            List<String> needs = console.needLines();
            List<ResearchProjects.Project> projects = console.projects();
            console.computeStatus();
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new FormulaLabMenu(id, inv, console, console.dataAccess, needs, projects),
                    Component.literal("Formula Lab")), buf -> {
                buf.writeBlockPos(pos);
                FormulaLabMenu.writeNeeds(buf, needs);
                FormulaLabMenu.writeProjects(buf, projects);
            });
        }
        return InteractionResult.SUCCESS;
    }

    /** Particles where a casing or a window is missing (or where something has to be cleared away). */
    static void markWrongSpots(ServerLevel level, BlockPos console, Direction front, List<FormulaLabShape.Spot> wrong) {
        for (FormulaLabShape.Spot s : wrong) {
            int[] o = FormulaLabShape.offset(s, front.getStepX(), front.getStepZ());
            double x = console.getX() + o[0] + 0.5, y = console.getY() + o[1] + 0.5, z = console.getZ() + o[2] + 0.5;
            level.sendParticles(s.need() == FormulaLabShape.Need.AIR ? ParticleTypes.SMOKE : ParticleTypes.ANGRY_VILLAGER, x, y, z, 3, 0.2, 0.2, 0.2, 0);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        // a research under way fails, then everything inside drops (not when only ACTIVE/FACING changed)
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof FormulaLabConsoleBlockEntity console) {
            console.broken();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** While a research runs: glyphs drawn into the chamber, and the screen's glow (client side). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) return;
        Direction front = state.getValue(FACING);
        int[] c = FormulaLabShape.chamber(front.getStepX(), front.getStepZ());
        double x = pos.getX() + c[0] + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + c[2] + 0.5;
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.ENCHANT, x + random.nextGaussian() * 0.3, y + 0.6, z + random.nextGaussian() * 0.3,
                    (random.nextDouble() - 0.5) * 0.4, -0.6, (random.nextDouble() - 0.5) * 0.4);
        }
        if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.01, 0);
        if (random.nextInt(60) == 0) level.playLocalSound(x, y, z, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.5F, 1.6F, false);
    }
}
