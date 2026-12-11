package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Battery Port: where power goes into a battery bank (input, blue) or comes out (output, orange). Sneak-right-click switches
 * it; right-click opens its bank's window.
 */
public class BatteryPortBlock extends Block {
    public static final BooleanProperty OUTPUT = BooleanProperty.create("output");

    public BatteryPortBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(OUTPUT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OUTPUT);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            boolean out = !state.getValue(OUTPUT);
            level.setBlock(pos, state.setValue(OUTPUT, out), 3);
            level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.6F, out ? 1.2F : 0.8F);
            sp.displayClientMessage(Component.literal(out ? "§6[Battery Port] Output: power comes out here." : "§b[Battery Port] Input: power goes in here."), true);
            return InteractionResult.SUCCESS;
        }
        BlockPos c = PowerIndex.controllerOf(level, pos);
        if (c != null && level.getBlockEntity(c) instanceof BatteryControllerBlockEntity bank) bank.use(sp);
        else sp.displayClientMessage(Component.literal("§c[Battery Port] It isn't joined to a Battery Controller (through cells or ports)."), true);
        return InteractionResult.SUCCESS;
    }
}
