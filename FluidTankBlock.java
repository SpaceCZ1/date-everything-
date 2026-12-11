package datealive;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** The Fluid Tank's block: a PowerMachineBlock whose glass shows how full it is (FILL, 0 to 4). */
public class FluidTankBlock extends PowerMachineBlock {
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);

    public FluidTankBlock(Properties properties) {
        super(properties, FluidTankBlockEntity::new, false);
        this.registerDefaultState(this.defaultBlockState().setValue(FILL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FILL);
    }
}
