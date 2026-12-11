package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A placed Reiryoku Container: its Reiryoku, and what it holds at most. Its block shows how full it is. Reiryoku Conduits beside
 * it draw from it (before they draw from a Fissure Extractor).
 */
public class ReiryokuContainerBlockEntity extends BlockEntity implements ReiryokuNode {
    private int amount, max;

    public ReiryokuContainerBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.REIRYOKU_CONTAINER_BE.get(), pos, state);
    }

    public int amount() {
        return amount;
    }

    /** What it holds at most (the config's capacity when nothing says otherwise). */
    public int max() {
        return max > 0 ? max : DateALiveConfig.reiryokuRules().containerCapacity();
    }

    public void set(int amount, int max) {
        this.max = Math.max(0, max);
        this.amount = Math.max(0, Math.min(amount, max()));
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState st = this.level.getBlockState(this.worldPosition);
            if (st.getBlock() instanceof ReiryokuContainerBlock) {
                int fill = Reiryoku.fillLevel(this.amount, max());
                if (st.getValue(ReiryokuContainerBlock.FILL) != fill) this.level.setBlock(this.worldPosition, st.setValue(ReiryokuContainerBlock.FILL, fill), 3);
            }
        }
    }

    @Override
    public int giveReiryoku(int max, boolean simulate) {
        int take = Math.max(0, Math.min(max, amount));
        if (!simulate && take > 0) set(amount - take, max());
        return take;
    }

    @Override
    public boolean isStore() {
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("reiryoku", amount);
        tag.putInt("max", max);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        amount = tag.getInt("reiryoku");
        max = tag.getInt("max");
    }
}
