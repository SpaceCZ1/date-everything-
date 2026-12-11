package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * The Reiryoku Condenser (docs/31): packs the Reiryoku of full Reiryoku Containers into Condensed Reiryoku Cells, the fuel that
 * gets a shuttle into orbit. Full containers in, empty cells in; it empties the containers into its store (they come back out
 * empty), and on FE condenses a cell's worth into each empty cell.
 */
public class ReiryokuCondenserBlockEntity extends PowerBlockEntity {
    private int reiryoku, progress;
    private Orbit.Condenser.Status status = Orbit.Condenser.Status.IDLE;

    public ReiryokuCondenserBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.CONDENSER_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, Orbit.Condenser.SLOTS);
    }

    static Orbit.CondenserRules rules() {
        return DateALiveConfig.condenserRules();
    }

    @Override
    public Kind kind() {
        return Kind.CONDENSER;
    }

    @Override
    public List<SlotSpec> slots() {
        List<SlotSpec> out = new ArrayList<>();
        for (int i = 0; i < Orbit.Condenser.SLOTS; i++) {
            out.add(new SlotSpec(i, Orbit.Condenser.AT[i][0], Orbit.Condenser.AT[i][1], i == Orbit.Condenser.OUT || i == Orbit.Condenser.EMPTIED));
        }
        return out;
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        if (slot == Orbit.Condenser.CONTAINERS) return ReiryokuContainerItem.isContainer(stack) && ReiryokuContainerItem.amount(stack) > 0;
        if (slot == Orbit.Condenser.EMPTY_CELLS) return stack.is(DateALiveMod.EMPTY_REIRYOKU_CELL.get());
        return false;
    }

    public int reiryoku() {
        return reiryoku;
    }

    public Orbit.Condenser.Status condenserStatus() {
        return status;
    }

    @Override
    protected void tick() {
        Orbit.CondenserRules r = rules();
        // draw in a full container when its Reiryoku fits
        ItemStack in = inventory.getStackInSlot(Orbit.Condenser.CONTAINERS);
        int amount = ReiryokuContainerItem.amount(in);
        if (!in.isEmpty() && amount > 0 && reiryoku + amount <= Orbit.Condenser.buffer(r)) {
            ItemStack empty = ReiryokuContainerItem.of(in.getItem(), 0, ReiryokuContainerItem.max(in));
            if (fits(Orbit.Condenser.EMPTIED, empty)) {
                reiryoku += amount;
                output(Orbit.Condenser.EMPTIED, empty);
                in.shrink(1);
                inventory.setStackInSlot(Orbit.Condenser.CONTAINERS, in);
            }
        }
        ItemStack cell = inventory.getStackInSlot(Orbit.Condenser.EMPTY_CELLS);
        ItemStack made = new ItemStack(DateALiveMod.CONDENSED_REIRYOKU_CELL.get());
        status = Orbit.Condenser.status(reiryoku, !cell.isEmpty(), fits(Orbit.Condenser.OUT, made), energy.getEnergyStored(), r);
        if (status == Orbit.Condenser.Status.WORKING) {
            energy.use(Orbit.Condenser.fePerTick(r));
            if (++progress >= Math.max(1, r.seconds() * 20)) {
                progress = 0;
                reiryoku -= r.reiryokuPerCell();
                cell.shrink(1);
                inventory.setStackInSlot(Orbit.Condenser.EMPTY_CELLS, cell);
                output(Orbit.Condenser.OUT, made);
            }
        } else if (status != Orbit.Condenser.Status.NO_POWER) {
            progress = 0;
        }
        boolean on = status == Orbit.Condenser.Status.WORKING;
        if (getBlockState().hasProperty(PowerMachineBlock.ACTIVE) && getBlockState().getValue(PowerMachineBlock.ACTIVE) != on)
            this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, on), 3);
        setChanged();
    }

    /** 6-7 its Reiryoku, 8-9 its store's size, 10 progress (percent). */
    @Override
    protected int extra(int index) {
        Orbit.CondenserRules r = rules();
        return switch (index) {
            case 6 -> lo(reiryoku);
            case 7 -> hi(reiryoku);
            case 8 -> lo(Orbit.Condenser.buffer(r));
            case 9 -> hi(Orbit.Condenser.buffer(r));
            case 10 -> progress * 100 / Math.max(1, r.seconds() * 20);
            default -> 0;
        };
    }

    @Override
    protected int status() {
        return status.ordinal();
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("reiryoku", reiryoku);
        tag.putInt("progress", progress);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        reiryoku = tag.getInt("reiryoku");
        progress = tag.getInt("progress");
    }
}
