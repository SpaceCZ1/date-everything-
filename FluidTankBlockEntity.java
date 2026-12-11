package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A Fluid Tank: holds one fluid (32 buckets), filled and drained by pipes, pumps, machines and buckets. Its glass shows how full
 * it is (FluidTankBlock.FILL, in fifths).
 */
public class FluidTankBlockEntity extends BlockEntity {
    public final FluidTank tank;

    public FluidTankBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.FLUID_TANK_BE.get(), pos, state);
        this.tank = new FluidTank(Math.max(1, DateALiveConfig.fluidRules().tankCapacity())) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
    }

    /** How full, in fifths (0: empty; 4: four fifths or more). */
    public static int fill(int amount, int capacity) {
        if (amount <= 0 || capacity <= 0) return 0;
        return Math.max(1, Math.min(4, (int) ((long) amount * 5 / capacity)));
    }

    public void serverTick() {
        if (this.level == null || this.level.getGameTime() % 10 != 0) return;
        BlockState s = getBlockState();
        if (!s.hasProperty(FluidTankBlock.FILL)) return;
        int f = fill(tank.getFluidAmount(), tank.getCapacity());
        if (s.getValue(FluidTankBlock.FILL) != f) this.level.setBlock(this.worldPosition, s.setValue(FluidTankBlock.FILL, f), 3);
    }

    public String statusLine() {
        FluidStack f = tank.getFluid();
        if (f.isEmpty()) return "§b[Fluid Tank] §fEmpty §7(holds " + String.format("%,d", tank.getCapacity()) + " mB).";
        return "§b[Fluid Tank] §f" + String.format("%,d", f.getAmount()) + " / " + String.format("%,d", tank.getCapacity()) + " mB of " + f.getHoverName().getString() + ".";
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("tank"));
    }
}
