package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bunker Wall and Bunker Glass: the reinforced blocks bunkers are built from. In a bunker whose core has HP they hold against
 * explosions, mine much slower for anyone but the owner, and each one broken costs the core HP (BunkerService). Elsewhere,
 * ordinary tough blocks.
 */
public class BunkerWallBlock extends Block {
    public BunkerWallBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter getter, BlockPos pos) {
        float base = super.getDestroyProgress(state, player, getter, pos);
        return getter instanceof Level level ? base / BunkerService.miningFactor(level, pos, player) : base;
    }
}
