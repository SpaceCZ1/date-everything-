package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A crashed DEM ship's core (ShipCoreBlockEntity): it launches the ship's Bandersnatch guard, and can't be broken until the
 * guard is beaten. Right-click: what's left of the guard.
 */
public class ShipCoreBlock extends Block implements EntityBlock {
    public ShipCoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShipCoreBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, p, st, be) -> {
            if (be instanceof ShipCoreBlockEntity core) core.tick();
        };
    }

    /** Locked while its guard is up (creative players can still break it). */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (!player.isCreative() && level.getBlockEntity(pos) instanceof ShipCoreBlockEntity core && !core.unlocked()) return 0.0F;
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ShipCoreBlockEntity core) {
            if (core.unlocked()) player.displayClientMessage(Component.literal("§a[DEM Wreck] Its defenses are down. §7The cargo crates are open."), true);
            else player.displayClientMessage(Component.literal("§c[DEM Wreck] Its Bandersnatch guard is up: §f" + core.wavesLeft()
                    + "§c wave" + (core.wavesLeft() == 1 ? "" : "s") + " left. §7Beat them to open the crates."), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
