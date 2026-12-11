package datealive;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A machine's water tank as the blocks around it see it: they can fill it (a pipe, a pump, a bucket), never draw from it, so
 * one machine never drains another.
 */
public final class FillOnlyTank implements IFluidHandler {
    private final FluidTank tank;

    public FillOnlyTank(FluidTank tank) {
        this.tank = tank;
    }

    public static FluidTank water(int capacity, Runnable changed) {
        return new FluidTank(Math.max(1, capacity), fs -> fs.is(net.minecraft.world.level.material.Fluids.WATER)) {
            @Override
            protected void onContentsChanged() {
                changed.run();
            }
        };
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int i) {
        return tank.getFluid();
    }

    @Override
    public int getTankCapacity(int i) {
        return tank.getCapacity();
    }

    @Override
    public boolean isFluidValid(int i, FluidStack stack) {
        return tank.isFluidValid(stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return tank.fill(resource, action);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return FluidStack.EMPTY;
    }
}
