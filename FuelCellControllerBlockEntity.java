package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;

/**
 * A fuel cell stack: the Fuel Cell Controller, and the Fuel Cells and Pressure Regulators joined to it face to face (any
 * shape). It burns Hydrogen or Hydrazine Canisters from its slots; each running cell makes power. The cells build pressure the
 * regulators must vent (FuelCellRules: hydrazine runs hotter, so each regulator handles fewer cells). Past what they handle the
 * pressure climbs; at 100% the stack ruptures and explodes (gamerule powerFailures), or shuts itself down (off). Spent
 * canisters come back empty. The button turns it on and off.
 */
public class FuelCellControllerBlockEntity extends PowerBlockEntity {
    public static final int FUEL_SLOTS = 4, EMPTIES = 4;

    private int cells, regulators, pressure, fuelLeft, fuelMax, made;
    private Power.Fuel fuel;
    private boolean on = true, shutDown, checked, twoControllers, warned, awarded;

    public FuelCellControllerBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.FUEL_CELL_CONTROLLER_BE.get(), pos, state, rules().capacity(), 0, rules().capacity(), 5);
    }

    static Power.FuelCellRules rules() {
        return DateALiveConfig.fuelCellRules();
    }

    public int cells() { return cells; }
    public int regulators() { return regulators; }
    public int pressure() { return pressure; }
    public boolean on() { return on; }
    public boolean shutDown() { return shutDown; }
    public Power.Fuel fuel() { return fuel; }
    public int made() { return made; }

    public void setPressure(int p) {
        pressure = Power.clamp(p, 0, Power.PRESSURE_MAX);
    }

    static boolean part(Block b) {
        return b == DateALiveMod.FUEL_CELL.get() || b == DateALiveMod.PRESSURE_REGULATOR.get();
    }

    public void refresh() {
        checked = true;
        BlockPos o = this.worldPosition;
        Power.FuelCellRules r = rules();
        List<int[]> joined = Power.joined(new int[]{o.getX(), o.getY(), o.getZ()}, p -> part(this.level.getBlockState(new BlockPos(p[0], p[1], p[2])).getBlock()),
                Math.max(1, r.maxCells()) * 2);
        int c = 0, g = 0;
        twoControllers = false;
        for (int[] p : joined) {
            BlockPos at = new BlockPos(p[0], p[1], p[2]);
            if (this.level.getBlockState(at).is(DateALiveMod.FUEL_CELL.get())) c++;
            else g++;
            for (Direction d : Direction.values()) {
                BlockPos n = at.relative(d);
                if (!n.equals(o) && this.level.getBlockState(n).is(DateALiveMod.FUEL_CELL_CONTROLLER.get())) twoControllers = true;
            }
        }
        cells = twoControllers ? 0 : Math.min(c, Math.max(0, r.maxCells()));
        regulators = twoControllers ? 0 : g;
    }

    /** The next canister's fuel, from the first slot that has one (null: none). */
    int nextFuelSlot() {
        for (int i = 0; i < FUEL_SLOTS; i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (CanisterItem.is(s, CanisterItem.Content.HYDROGEN) || CanisterItem.is(s, CanisterItem.Content.HYDRAZINE)) return i;
        }
        return -1;
    }

    @Override
    protected void tick() {
        Power.FuelCellRules r = rules();
        if (!checked || this.level.getGameTime() % 40 == 0) refresh();
        made = 0;
        if (on && !shutDown && cells > 0) {
            if (fuelLeft <= 0) {
                int slot = nextFuelSlot();
                if (slot >= 0 && fits(EMPTIES, CanisterItem.empty(1))) {
                    fuel = CanisterItem.is(inventory.getStackInSlot(slot), CanisterItem.Content.HYDRAZINE) ? Power.Fuel.HYDRAZINE : Power.Fuel.HYDROGEN;
                    inventory.extractItem(slot, 1, false);
                    output(EMPTIES, CanisterItem.empty(1));
                    fuelLeft = fuelMax = r.energy(fuel);
                } else {
                    fuel = fuelLeft > 0 ? fuel : null;
                }
            }
            if (fuelLeft > 0 && fuel != null) {
                int want = Math.min(cells * r.perCell(fuel), fuelLeft);
                made = energy.add(want);
                fuelLeft -= made;
                setChanged();
            }
        }
        pushEnergy(Math.max(1_000, cells * Math.max(r.perCell(Power.Fuel.HYDROGEN), r.perCell(Power.Fuel.HYDRAZINE)) * 2));
        if (this.level.getGameTime() % 20 == 0) second(r);
        boolean lit = made > 0;
        if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != lit) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, lit), 3);
    }

    /** Once a second: the pressure. */
    void second(Power.FuelCellRules r) {
        int before = pressure;
        pressure = Power.pressure(pressure, cells, regulators, fuel == null ? Power.Fuel.HYDROGEN : fuel, made > 0, r);
        if (pressure != before) setChanged();
        if (made > 0 && !awarded) {
            ServerPlayer p = ownerPlayer();
            if (p != null) {
                ModAdvancements.award(p, "fuel_cell");
                awarded = true;
            }
        }
        if (pressure >= Power.PRESSURE_WARN && !warned) {
            warned = true;
            this.level.playSound(null, this.worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.5F);
            tell("§c[Fuel Cells] Pressure at " + pressure / 10 + "%: add Pressure Regulators or run fewer cells!", false);
        }
        if (pressure < Power.PRESSURE_WARN) warned = false;
        if (pressure >= Power.PRESSURE_MAX) rupture(r);
    }

    /** At 100%: it explodes (gamerule powerFailures) or shuts itself down. */
    void rupture(Power.FuelCellRules r) {
        shutDown = true;
        on = false;
        setChanged();
        BlockPos p = this.worldPosition;
        if (this.level.getGameRules().getBoolean(DateALiveMod.POWER_FAILURES_RULE)) {
            tell("§4[Fuel Cells] The stack ruptured!", false);
            Level.ExplosionInteraction how = DateALiveConfig.explosionsBreakBlocks() ? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE;
            this.level.explode(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, Power.rupturePower(cells, r), false, how);
        } else {
            tell("§6[Fuel Cells] Too much pressure: the stack shut itself down. Let it vent, then turn it on.", false);
            this.level.playSound(null, p, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);
            if (this.level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CLOUD, p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.05);
        }
    }

    @Override
    public boolean button(ServerPlayer player, int id) {
        if (id != 0) return false;
        if (!on && shutDown && pressure > Power.PRESSURE_RESTART) {
            player.displayClientMessage(Component.literal("§c[Fuel Cells] The pressure is still too high to restart (" + pressure / 10 + "%)."), true);
            return true;
        }
        on = !on;
        if (on) shutDown = false;
        setChanged();
        return true;
    }

    public Power.CellStatus cellStatus() {
        return Power.cellStatus(cells, on, fuelLeft > 0 || nextFuelSlot() >= 0, shutDown, pressure, energy.getEnergyStored(), energy.getMaxEnergyStored());
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        return slot < FUEL_SLOTS && (CanisterItem.is(stack, CanisterItem.Content.HYDROGEN) || CanisterItem.is(stack, CanisterItem.Content.HYDRAZINE));
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(0, 8, 22, false), new SlotSpec(1, 26, 22, false), new SlotSpec(2, 44, 22, false), new SlotSpec(3, 62, 22, false),
                new SlotSpec(EMPTIES, 152, 22, true));
    }

    @Override
    public IEnergyStorage energyFor(Direction side) {
        return energy;
    }

    @Override
    public Kind kind() {
        return Kind.FUEL_CELL;
    }

    @Override
    public void use(ServerPlayer player) {
        refresh();
        super.use(player);
    }

    @Override
    protected int status() {
        return twoControllers ? Power.CellStatus.values().length : cellStatus().ordinal();
    }

    @Override
    protected int extra(int i) {
        return switch (i) {
            case 6 -> cells;
            case 7 -> regulators;
            case 8 -> pressure;
            case 9 -> fuel == null || fuelLeft <= 0 ? 0 : fuel.ordinal() + 1;
            case 10 -> Power.percent(fuelLeft, fuelMax);
            case 11 -> on ? 1 : 0;
            case 12 -> lo(made);
            case 13 -> hi(made);
            default -> 0;
        };
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("pressure", pressure);
        tag.putInt("fuelLeft", fuelLeft);
        tag.putInt("fuelMax", fuelMax);
        tag.putString("fuel", fuel == null ? "" : fuel.name());
        tag.putBoolean("on", on);
        tag.putBoolean("shutDown", shutDown);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        pressure = tag.getInt("pressure");
        fuelLeft = tag.getInt("fuelLeft");
        fuelMax = tag.getInt("fuelMax");
        String f = tag.getString("fuel");
        fuel = f.isEmpty() ? null : "HYDRAZINE".equals(f) ? Power.Fuel.HYDRAZINE : Power.Fuel.HYDROGEN;
        on = !tag.contains("on") || tag.getBoolean("on");
        shutDown = tag.getBoolean("shutDown");
    }
}
