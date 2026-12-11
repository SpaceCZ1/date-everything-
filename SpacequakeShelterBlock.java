package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Spacequake Shelter: a Shelter Core with HP (ShelterCoreBlockEntity). Placed on its own it protects everyone within a
 * few blocks; built into a bunker by a Bunker Kit, everyone inside the bunker. Right-click it for its window; right-click it
 * with a repair material to repair it (sneak: as much as it needs). Each player may keep a few (maxPerPlayer).
 *
 * <p>It has no block-state properties, so the shelter's own block state and model files keep working as they are.
 */
public class SpacequakeShelterBlock extends Block implements EntityBlock {

    public SpacequakeShelterBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShelterCoreBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, p, st, be) -> {
            if (be instanceof ShelterCoreBlockEntity core) core.serverTick();
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide() || !(placer instanceof ServerPlayer player) || !(level instanceof ServerLevel sl)) return;
        String no = BunkerService.placed(sl, pos, player);
        if (no != null) {
            player.displayClientMessage(Component.literal(no), true);
            level.destroyBlock(pos, !player.getAbilities().instabuild);
            return;
        }
        if (level.getBlockEntity(pos) instanceof ShelterCoreBlockEntity core) core.placed(player);
        player.displayClientMessage(Component.literal("§a[AST] Territory Field established! Everyone within "
                + DateALiveConfig.coreRules().standaloneRadius() + " blocks of it is safe from spacequakes."), true);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof ShelterCoreBlockEntity core) core.use(sp);
        return InteractionResult.SUCCESS;
    }

    /** A repair material on it: repairs it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (ShelterCoreBlockEntity.repairValue(stack) <= 0 || !(level.getBlockEntity(pos) instanceof ShelterCoreBlockEntity core)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int gained = core.repairWith(player, stack, player.isShiftKeyDown());
            player.displayClientMessage(Component.literal(gained > 0 ? "§aRepaired +" + gained + " HP (" + core.hp() + " / " + core.maxHp() + ")"
                    : "§7It's at full HP (" + core.maxHp() + ")."), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof ShelterCoreBlockEntity core) core.broken(level, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
