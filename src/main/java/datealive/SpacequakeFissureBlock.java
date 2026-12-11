package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A spacequake fissure: a crack in the world where raw Reiryoku seeps up. Rare on the surface, and sometimes left where a
 * spacequake struck. It can't be broken (only in creative); a Fissure Extractor built over it draws its Reiryoku into
 * containers, and it refills by the day. It glows, and wisps of Reiryoku rise from it, by how full it is (GLOW 0..3; 0 is dormant).
 */
public class SpacequakeFissureBlock extends Block implements EntityBlock {
    public static final IntegerProperty GLOW = IntegerProperty.create("glow", 0, 3);

    public SpacequakeFissureBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(GLOW, 3));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GLOW);
    }

    /** Its light: a little even when dormant, so a fissure can be found at night. */
    public static int light(BlockState state) {
        return 4 + 3 * state.getValue(GLOW);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpacequakeFissureBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, p, st, be) -> {
            if (be instanceof SpacequakeFissureBlockEntity fissure) fissure.tick();
        };
    }

    /** Right-click: how much it holds, and when it's full again. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SpacequakeFissureBlockEntity f) {
            int charge = f.charge();
            player.displayClientMessage(Component.literal((charge > 0 ? "§d[Fissure] " : "§8[Fissure, dormant] ")
                    + Reiryoku.fissureText(charge, f.capacity(), f.ticksToFull())), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int glow = state.getValue(GLOW);
        double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
        for (int i = 0; i < glow + 1; i++) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, x + (random.nextDouble() - 0.5) * 0.8, y + random.nextDouble() * 0.2,
                    z + (random.nextDouble() - 0.5) * 0.8, 0, 0.05 + 0.03 * glow, 0);
        }
        if (glow >= 2 && random.nextInt(4 - glow + 1) == 0) {         // a wisp that rises high: seen from far away
            level.addParticle(ParticleTypes.END_ROD, x + (random.nextDouble() - 0.5) * 0.4, y, z + (random.nextDouble() - 0.5) * 0.4,
                    0, 0.25 + 0.1 * glow, 0);
        }
    }
}
