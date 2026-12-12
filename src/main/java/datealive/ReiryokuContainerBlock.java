package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * A Reiryoku Container, placed: around a Blank Ritual it feeds the spacequake ritual. It keeps its Reiryoku when it's broken and
 * placed again (the item carries it). It shows (and lights up) by how full it is: FILL 0 empty .. 4 full.
 */
public class ReiryokuContainerBlock extends Block implements EntityBlock {
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 14, 13);

    public ReiryokuContainerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FILL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL);
    }

    public static int light(BlockState state) {
        return state.getValue(FILL) * 3;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReiryokuContainerBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ReiryokuContainerBlockEntity be) {
            be.set(ReiryokuContainerItem.amount(stack), ReiryokuContainerItem.max(stack));
        }
    }

    /** Breaking it gives the container back with its Reiryoku (instead of a loot table). */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> out = new ArrayList<>();
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        int amount = be instanceof ReiryokuContainerBlockEntity c ? c.amount() : 0, max = be instanceof ReiryokuContainerBlockEntity c2 ? c2.max() : 0;
        out.add(ReiryokuContainerItem.of(DateALiveMod.REIRYOKU_CONTAINER_ITEM.get(), amount, max));
        return out;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ReiryokuContainerBlockEntity be) {
            player.displayClientMessage(Component.literal(be.amount() > 0 ? "§d" + Reiryoku.containerText(be.amount(), be.max()) : "§7An empty Reiryoku Container"), true);
        }
        return InteractionResult.SUCCESS;
    }
}
