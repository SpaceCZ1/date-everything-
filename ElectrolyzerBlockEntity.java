package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.List;

/**
 * The High-Voltage Electrolyzer: splits water into hydrogen (or, far more slowly, separates out deuterium) and presses it into
 * empty Pressurized Fuel Canisters. Water comes in from pipes, pumps, tanks around it, or a bucket; it runs on power. The
 * button switches what it makes (the job underway finishes as it started).
 */
public class ElectrolyzerBlockEntity extends PowerBlockEntity {
    public static final int IN = 0, OUT = 1;

    public final FluidTank water;
    private final IFluidHandler intake;
    private Power.Gas mode = Power.Gas.HYDROGEN, working;
    private int done, job;
    private Power.MachineStatus status = Power.MachineStatus.NO_WATER;

    public ElectrolyzerBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.ELECTROLYZER_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, 2);
        this.water = FillOnlyTank.water(rules().waterTank(), this::setChanged);
        this.intake = new FillOnlyTank(water);
    }

    static Power.ElectrolyzerRules rules() {
        return DateALiveConfig.electrolyzerRules();
    }

    public Power.Gas mode() { return mode; }
    public Power.Gas working() { return working; }
    public Power.MachineStatus machineStatus() { return status; }

    static int waterFor(Power.Gas g, Power.ElectrolyzerRules r) {
        return Math.max(0, g == Power.Gas.DEUTERIUM ? r.deuteriumWater() : r.hydrogenWater());
    }

    static int energyFor(Power.Gas g, Power.ElectrolyzerRules r) {
        return Math.max(1, g == Power.Gas.DEUTERIUM ? r.deuteriumEnergy() : r.hydrogenEnergy());
    }

    static ItemStack product(Power.Gas g) {
        return new ItemStack(g == Power.Gas.DEUTERIUM ? DateALiveMod.DEUTERIUM_CANISTER.get() : DateALiveMod.HYDROGEN_CANISTER.get());
    }

    @Override
    protected void tick() {
        Power.ElectrolyzerRules r = rules();
        pullWater(water, 500);
        if (working == null) {
            boolean wet = water.getFluidAmount() >= waterFor(mode, r), can = CanisterItem.is(inventory.getStackInSlot(IN), CanisterItem.Content.EMPTY);
            if (wet && can && fits(OUT, product(mode))) {
                water.drain(waterFor(mode, r), IFluidHandler.FluidAction.EXECUTE);
                inventory.extractItem(IN, 1, false);
                working = mode;
                job = energyFor(mode, r);
                done = 0;
                setChanged();
            }
        }
        if (working != null) {
            done += energy.use(Math.min(Math.max(1, r.fePerTick()), job - done));
            if (done >= job && output(OUT, product(working))) {
                ServerPlayer p = ownerPlayer();
                if (p != null) ModAdvancements.award(p, "fuel_canister");
                working = null;
                done = job = 0;
            }
            setChanged();
        }
        status = Power.machineStatus(working != null || water.getFluidAmount() >= waterFor(mode, r),
                working != null || CanisterItem.is(inventory.getStackInSlot(IN), CanisterItem.Content.EMPTY), true,
                working != null || fits(OUT, product(mode)), energy.getEnergyStored(), r.fePerTick(), working != null);
        boolean on = status == Power.MachineStatus.WORKING;
        if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != on) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, on), 3);
    }

    @Override
    public boolean button(ServerPlayer player, int id) {
        if (id != 0) return false;
        mode = mode == Power.Gas.HYDROGEN ? Power.Gas.DEUTERIUM : Power.Gas.HYDROGEN;
        setChanged();
        return true;
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        return slot == IN && CanisterItem.is(stack, CanisterItem.Content.EMPTY);
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(IN, 26, 22, false), new SlotSpec(OUT, 134, 22, true));
    }

    @Override
    public IFluidHandler fluidFor(Direction side) {
        return intake;
    }

    @Override
    public Kind kind() {
        return Kind.ELECTROLYZER;
    }

    @Override
    protected int status() {
        return status.ordinal();
    }

    @Override
    protected int extra(int i) {
        return switch (i) {
            case 6 -> lo(water.getFluidAmount());
            case 7 -> hi(water.getFluidAmount());
            case 8 -> lo(water.getCapacity());
            case 9 -> hi(water.getCapacity());
            case 10 -> mode.ordinal();
            case 11 -> working == null ? 0 : Power.percent(done, job);
            case 12 -> working == null ? 0 : working.ordinal() + 1;
            default -> 0;
        };
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("water", water.writeToNBT(registries, new CompoundTag()));
        tag.putString("mode", mode.name());
        tag.putString("working", working == null ? "" : working.name());
        tag.putInt("done", done);
        tag.putInt("job", job);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        water.readFromNBT(registries, tag.getCompound("water"));
        mode = "DEUTERIUM".equals(tag.getString("mode")) ? Power.Gas.DEUTERIUM : Power.Gas.HYDROGEN;
        String w = tag.getString("working");
        working = w.isEmpty() ? null : "DEUTERIUM".equals(w) ? Power.Gas.DEUTERIUM : Power.Gas.HYDROGEN;
        done = tag.getInt("done");
        job = tag.getInt("job");
    }
}
