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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Fissure Extractor: place it on a fissure, with 8 Extractor Casings around the fissure at the fissure's height (dig out the
 * ground around it). Right-click opens its window; if anything is missing, it says what and marks the spots. ACTIVE while it draws.
 */
public class ReiryokuExtractorBlock extends Block implements EntityBlock {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public ReiryokuExtractorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReiryokuExtractorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, p, st, be) -> {
            if (be instanceof ReiryokuExtractorBlockEntity extractor) extractor.tick();
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player p && level.getBlockEntity(pos) instanceof ReiryokuExtractorBlockEntity be) be.setOwner(p.getUUID());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof ReiryokuExtractorBlockEntity be) {
            int missing = be.refreshShape();
            if (be.fissure() == null) {
                sp.displayClientMessage(Component.literal("§c[Extractor] It has to stand on a spacequake fissure."), true);
            } else if (missing > 0) {
                for (BlockPos at : be.wrongSpots()) {
                    ((ServerLevel) level).sendParticles(ParticleTypes.ANGRY_VILLAGER, at.getX() + 0.5, at.getY() + 0.9, at.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0);
                }
                sp.displayClientMessage(Component.literal("§c[Extractor] " + Reiryoku.casingProblem(missing) + ". The marked spots are wrong."), true);
                level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, 1.4F);
            }
            be.setOwner(sp.getUUID());
            be.computeStatus();
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new ReiryokuExtractorMenu(id, inv, be, be.dataAccess),
                    Component.literal("Fissure Extractor")), pos);
        }
        return InteractionResult.SUCCESS;
    }

    // what's inside drops when it's broken (before super.onRemove deletes the block entity)
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof ReiryokuExtractorBlockEntity be) {
            be.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
