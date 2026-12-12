package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * The CR-Unit Fabricator. It stands on a 3x3 platform (iron blocks, redstone blocks in the corners); its add-ons go around it
 * on that platform (FabricatorShape). Right-click opens it; if the platform isn't right, the wrong spots are marked with
 * particles and the window says so.
 */
public class AstFabricatorBlock extends Block implements EntityBlock {

    public AstFabricatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AstFabricatorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, p, st, be) -> {
            if (be instanceof AstFabricatorBlockEntity fabricator) {
                fabricator.tick();
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof AstFabricatorBlockEntity fabricator) {
            List<FabricatorShape.Spot> wrong = fabricator.refreshShape();
            if (!wrong.isEmpty()) {
                markWrongSpots((ServerLevel) level, pos, wrong);
                sp.displayClientMessage(Component.literal("§c[Fabricator] " + FabricatorShape.problem(wrong) + ". The marked spots are wrong."), true);
                level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, 1.4F);
            }
            fabricator.computeStatus();
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new AstFabricatorMenu(id, inv, fabricator, fabricator.dataAccess),
                    Component.literal("CR-Unit Fabricator")), pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Particles over each platform spot that's wrong. */
    static void markWrongSpots(ServerLevel level, BlockPos pos, List<FabricatorShape.Spot> wrong) {
        for (FabricatorShape.Spot s : wrong) {
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, pos.getX() + s.dx() + 0.5, pos.getY() + s.dy() + 0.9, pos.getZ() + s.dz() + 0.5, 3, 0.2, 0.2, 0.2, 0);
        }
    }

    // FIX: drop everything inside when the machine is broken. This has to happen BEFORE super.onRemove,
    // because that call deletes the block entity.
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof AstFabricatorBlockEntity fabricator) {
                fabricator.dropContents(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
