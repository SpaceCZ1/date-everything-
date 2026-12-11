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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The fusion reactor's controller, on a face of a 5x5x5 reactor (Power.fusionShape): casing edges, faces of casing, glass and
 * ports, 26 magnetic coils inside around an empty plasma chamber. Charge it through its Power Ports with the ignition energy,
 * load fuel (Deuterium and Tritium Canisters, or a Hydrogen Canister with a full Reiryoku Container, as the config's fuel
 * says), give it water through its Coolant Ports, and Ignite: it heats the plasma, then burns, making a great deal of power
 * that its Power Ports send out. The burn heats it; water cools it. Too hot and it melts down: an explosion (gamerule
 * powerFailures), or a scram (off: it shuts down and cools). Out of fuel, it goes out safely.
 */
public class FusionControllerBlockEntity extends PowerBlockEntity {
    public static final int D = 0, T = 1, H = 2, R = 3, EMPTIES = 4, DRAINED = 5;

    public final FluidTank coolant;
    private final IFluidHandler coolantIn;
    private Power.FusionState state = Power.FusionState.COLD;
    private Power.FusionShape shape = new Power.FusionShape(List.of(new int[]{0, 0, 0}), 0, 0, 0);
    private final List<BlockPos> powerPorts = new ArrayList<>(), coolantPorts = new ArrayList<>();
    private final Set<BlockPos> parts = new HashSet<>();
    private boolean checked, lastWasDT;
    private int burnMax = 1;

    public FusionControllerBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.FUSION_CONTROLLER_BE.get(), pos, state, rules().capacity(), rules().pushRate(), rules().pushRate(), 6);
        this.coolant = FillOnlyTank.water(16_000, this::setChanged);
        this.coolantIn = new FillOnlyTank(coolant);
    }

    static Power.FusionRules rules() {
        return DateALiveConfig.fusionRules();
    }

    public Power.FusionState state() { return state; }
    public Power.FusionShape shape() { return shape; }
    public List<BlockPos> powerPorts() { return powerPorts; }

    public void setState(Power.FusionState s) {
        state = s;
        setChanged();
    }

    /** The plasma chamber: two blocks in from the controller. */
    public BlockPos center() {
        Direction facing = getBlockState().hasProperty(PowerMachineBlock.FACING) ? getBlockState().getValue(PowerMachineBlock.FACING) : Direction.NORTH;
        return this.worldPosition.relative(facing.getOpposite(), 2);
    }

    Power.Part part(BlockPos p) {
        BlockState s = this.level.getBlockState(p);
        Block b = s.getBlock();
        if (s.isAir()) return Power.Part.AIR;
        if (b == DateALiveMod.REACTOR_CASING.get()) return Power.Part.CASING;
        if (b == DateALiveMod.REACTOR_GLASS.get()) return Power.Part.GLASS;
        if (b == DateALiveMod.MAGNETIC_COIL.get()) return Power.Part.COIL;
        if (b == DateALiveMod.FUSION_CONTROLLER.get()) return Power.Part.CONTROLLER;
        if (b == DateALiveMod.REACTOR_COOLANT_PORT.get()) return Power.Part.COOLANT_PORT;
        if (b == DateALiveMod.REACTOR_POWER_PORT.get()) return Power.Part.POWER_PORT;
        return Power.Part.NONE;
    }

    public Power.FusionShape refresh() {
        checked = true;
        BlockPos c = center();
        shape = Power.fusionShape((x, y, z) -> part(c.offset(x, y, z)));
        PowerIndex.unport(this.level, this.worldPosition);
        powerPorts.clear();
        coolantPorts.clear();
        parts.clear();
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos p = c.offset(x, y, z);
                    Power.Part k = part(p);
                    if (k != Power.Part.AIR) parts.add(p);
                    if (!shape.ok()) continue;
                    if (k == Power.Part.POWER_PORT) {
                        powerPorts.add(p);
                        PowerIndex.port(this.level, p, this.worldPosition);
                    } else if (k == Power.Part.COOLANT_PORT) {
                        coolantPorts.add(p);
                        PowerIndex.port(this.level, p, this.worldPosition);
                    }
                }
            }
        }
        return shape;
    }

    public List<BlockPos> wrongSpots() {
        List<BlockPos> out = new ArrayList<>();
        BlockPos c = center();
        for (int[] w : shape.wrong()) out.add(c.offset(w[0], w[1], w[2]));
        return out;
    }

    // ================================================================================================================ fuel
    static boolean full(ItemStack s) {
        return ReiryokuContainerItem.isContainer(s) && ReiryokuContainerItem.amount(s) >= DateALiveConfig.reiryokuRules().containerCapacity();
    }

    boolean dtReady(Power.FusionRules r) {
        return r.dt() && CanisterItem.is(inventory.getStackInSlot(D), CanisterItem.Content.DEUTERIUM) && CanisterItem.is(inventory.getStackInSlot(T), CanisterItem.Content.TRITIUM)
                && fits(EMPTIES, CanisterItem.empty(2));
    }

    boolean reiryokuReady(Power.FusionRules r) {
        if (!r.reiryoku() || !CanisterItem.is(inventory.getStackInSlot(H), CanisterItem.Content.HYDROGEN) || !full(inventory.getStackInSlot(R))) return false;
        return fits(EMPTIES, CanisterItem.empty(1)) && inventory.getStackInSlot(DRAINED).isEmpty();
    }

    public boolean fuelReady() {
        Power.FusionRules r = rules();
        return dtReady(r) || reiryokuReady(r);
    }

    int burnTicks(Power.FusionRules r) {
        return Math.max(1, dtReady(r) ? r.burnTicksDT() : r.burnTicksReiryoku());
    }

    void takeFuel(Power.FusionRules r) {
        if (dtReady(r)) {
            inventory.extractItem(D, 1, false);
            inventory.extractItem(T, 1, false);
            output(EMPTIES, CanisterItem.empty(2));
            lastWasDT = true;
        } else if (reiryokuReady(r)) {
            inventory.extractItem(H, 1, false);
            ItemStack container = inventory.extractItem(R, 1, false);
            output(EMPTIES, CanisterItem.empty(1));
            int cap = DateALiveConfig.reiryokuRules().containerCapacity();
            inventory.setStackInSlot(DRAINED, ReiryokuContainerItem.of(container.getItem(), 0, cap));
            lastWasDT = false;
        }
    }

    // ================================================================================================================ the burn
    @Override
    protected void tick() {
        Power.FusionRules r = rules();
        if (!checked || this.level.getGameTime() % 20 == 0) refresh();
        Power.FusionState before = state;
        Power.FusionState now = new Power.FusionState(state.phase(), state.heatup(), state.burnLeft(), state.heat(), energy.getEnergyStored());
        Power.FusionTick t = Power.fusionTick(now, shape.ok(), fuelReady(), burnTicks(r), coolant.getFluidAmount(), failures(), energy.getMaxEnergyStored(), r);
        if (t.tookFuel()) {
            burnMax = burnTicks(r);
            takeFuel(r);
        }
        if (t.waterUsed() > 0) coolant.drain(t.waterUsed(), IFluidHandler.FluidAction.EXECUTE);
        state = t.state();
        energy.set(state.stored());
        if (state.phase() == Power.Phase.BURNING) sendPower(r);
        if (state != before) setChanged();
        event(t.event(), r);
        boolean lit = state.phase() == Power.Phase.BURNING || state.phase() == Power.Phase.HEATING;
        if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != lit) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, lit), 3);
        if (lit && this.level instanceof ServerLevel sl && this.level.getGameTime() % 10 == 0) {
            BlockPos c = center();
            sl.sendParticles(ParticleTypes.END_ROD, c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.02);
        }
    }

    boolean failures() {
        return this.level.getGameRules().getBoolean(DateALiveMod.POWER_FAILURES_RULE);
    }

    /** While it burns, its Power Ports send its power out (never into the reactor itself). */
    void sendPower(Power.FusionRules r) {
        int left = Math.min(Math.max(0, r.pushRate()), energy.getEnergyStored());
        for (BlockPos port : powerPorts) {
            for (Direction d : Direction.values()) {
                if (left <= 0) break;
                BlockPos at = port.relative(d);
                if (parts.contains(at)) continue;
                IEnergyStorage other = this.level.getCapability(Capabilities.EnergyStorage.BLOCK, at, d.getOpposite());
                if (other == null || !other.canReceive()) continue;
                int got = other.receiveEnergy(left, false);
                energy.use(got);
                left -= got;
            }
        }
        state = new Power.FusionState(state.phase(), state.heatup(), state.burnLeft(), state.heat(), energy.getEnergyStored());
    }

    void event(Power.FusionEvent e, Power.FusionRules r) {
        BlockPos c = center();
        switch (e) {
            case IGNITED -> {
                this.level.playSound(null, c, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.6F);
                tell("§d[Fusion] Ignition! The plasma is burning.", false);
                ServerPlayer p = ownerPlayer();
                if (p != null) ModAdvancements.award(p, "fusion");
            }
            case FIZZLED -> tell("§c[Fusion] Ignition failed: power, fuel or the reactor's shape gave out.", false);
            case OUT_OF_FUEL -> tell("§6[Fusion] Out of fuel: the plasma went out.", false);
            case WARNING -> {
                this.level.playSound(null, c, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2.0F, 0.5F);
                tell("§c[Fusion] Overheating! " + state.heatPercent(r) + "%: more coolant, or shut it down!", false);
            }
            case SCRAM -> {
                this.level.playSound(null, c, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 2.0F, 0.5F);
                tell("§6[Fusion] SCRAM: the reactor shut itself down. It must cool before it's lit again.", false);
            }
            case MELTDOWN -> {
                tell("§4[Fusion] MELTDOWN!", false);
                energy.set(0);
                setChanged();
                Level.ExplosionInteraction how = DateALiveConfig.explosionsBreakBlocks() ? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE;
                this.level.explode(null, c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, Math.max(0, r.explosionPower()) / 10.0F, r.fire(), how);
            }
            default -> {}
        }
    }

    public Power.FusionStatus fusionStatus() {
        return Power.fusionStatus(shape.ok(), state.phase(), coolant.getFluidAmount() > 0, fuelReady(), energy.getEnergyStored(), state.heat(), rules());
    }

    @Override
    public boolean button(ServerPlayer player, int id) {
        Power.FusionRules r = rules();
        if (id == 0) {
            refresh();
            if (Power.canIgnite(shape.ok(), coolant.getFluidAmount() > 0, fuelReady(), energy.getEnergyStored(), state.phase(), r)) {
                state = new Power.FusionState(Power.Phase.HEATING, 0, 0, state.heat(), energy.getEnergyStored());
                setChanged();
            } else {
                player.displayClientMessage(Component.literal("§c[Fusion] It can't ignite: " + fusionStatus().text() + "."), true);
            }
            return true;
        }
        if (id == 1) {
            if (state.phase() == Power.Phase.BURNING || state.phase() == Power.Phase.HEATING) {
                state = new Power.FusionState(Power.Phase.OFF, 0, 0, state.heat(), energy.getEnergyStored());
                setChanged();
                tell("§7[Fusion] Shut down.", true);
            }
            return true;
        }
        return false;
    }

    @Override
    public void use(ServerPlayer player) {
        refresh();
        if (!shape.ok() && this.level instanceof ServerLevel sl) {
            for (BlockPos at : wrongSpots()) sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, at.getX() + 0.5, at.getY() + 0.9, at.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0);
            player.displayClientMessage(Component.literal("§c[Fusion] " + shape.problem() + ". The marked spots are wrong."), true);
        }
        super.use(player);
    }

    // ================================================================================================================ the ports
    /** A Power Port: it takes power in to charge the reactor while it's off, and gives it out while it burns. */
    public static IEnergyStorage powerPort(Level level, BlockPos port) {
        BlockPos c = PowerIndex.controllerOf(level, port);
        if (c == null || !(level.getBlockEntity(c) instanceof FusionControllerBlockEntity f)) return null;
        return new IEnergyStorage() {
            boolean burning() {
                return f.state.phase() == Power.Phase.BURNING;
            }

            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                if (burning()) return 0;
                int got = f.energy.receiveEnergy(toReceive, simulate);
                if (!simulate && got > 0) f.state = new Power.FusionState(f.state.phase(), f.state.heatup(), f.state.burnLeft(), f.state.heat(), f.energy.getEnergyStored());
                return got;
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                if (!burning()) return 0;
                int got = f.energy.extractEnergy(toExtract, simulate);
                if (!simulate && got > 0) f.state = new Power.FusionState(f.state.phase(), f.state.heatup(), f.state.burnLeft(), f.state.heat(), f.energy.getEnergyStored());
                return got;
            }

            @Override
            public int getEnergyStored() {
                return f.energy.getEnergyStored();
            }

            @Override
            public int getMaxEnergyStored() {
                return f.energy.getMaxEnergyStored();
            }

            @Override
            public boolean canExtract() {
                return burning();
            }

            @Override
            public boolean canReceive() {
                return !burning();
            }
        };
    }

    /** A Coolant Port: water in (only). */
    public static IFluidHandler coolantPort(Level level, BlockPos port) {
        BlockPos c = PowerIndex.controllerOf(level, port);
        return c != null && level.getBlockEntity(c) instanceof FusionControllerBlockEntity f ? f.coolantIn : null;
    }

    @Override
    public IEnergyStorage energyFor(Direction side) {
        return null;
    }

    @Override
    public void broken(Level level, BlockPos pos) {
        PowerIndex.unport(level, pos);
        super.broken(level, pos);
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        return switch (slot) {
            case D -> CanisterItem.is(stack, CanisterItem.Content.DEUTERIUM);
            case T -> CanisterItem.is(stack, CanisterItem.Content.TRITIUM);
            case H -> CanisterItem.is(stack, CanisterItem.Content.HYDROGEN);
            case R -> ReiryokuContainerItem.isContainer(stack);
            default -> false;
        };
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(D, 8, 22, false), new SlotSpec(T, 26, 22, false), new SlotSpec(H, 52, 22, false), new SlotSpec(R, 70, 22, false),
                new SlotSpec(EMPTIES, 134, 22, true), new SlotSpec(DRAINED, 152, 22, true));
    }

    @Override
    public Kind kind() {
        return Kind.FUSION;
    }

    @Override
    protected int status() {
        return fusionStatus().ordinal();
    }

    @Override
    protected int extra(int i) {
        Power.FusionRules r = rules();
        return switch (i) {
            case 6 -> state.phase().ordinal();
            case 7 -> state.heatPercent(r);
            case 8 -> Power.percent(state.heatup(), Math.max(1, r.heatupTicks()));
            case 9 -> Power.percent(state.burnLeft(), burnMax);
            case 10 -> lo(coolant.getFluidAmount());
            case 11 -> hi(coolant.getFluidAmount());
            case 12 -> lo(coolant.getCapacity());
            case 13 -> hi(coolant.getCapacity());
            case 14 -> r.fuel().ordinal();
            case 15 -> shape.wrong().size();
            case 16 -> Power.percent(energy.getEnergyStored(), r.ignitionEnergy());
            case 17 -> shape.ok() ? 1 : 0;
            default -> 0;
        };
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("coolant", coolant.writeToNBT(registries, new CompoundTag()));
        tag.putString("phase", state.phase().name());
        tag.putInt("heatup", state.heatup());
        tag.putInt("burnLeft", state.burnLeft());
        tag.putInt("heat", state.heat());
        tag.putInt("burnMax", burnMax);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        coolant.readFromNBT(registries, tag.getCompound("coolant"));
        Power.Phase phase = Power.Phase.OFF;
        for (Power.Phase p : Power.Phase.values()) if (p.name().equals(tag.getString("phase"))) phase = p;
        state = new Power.FusionState(phase, tag.getInt("heatup"), tag.getInt("burnLeft"), tag.getInt("heat"), tag.getInt("energy"));
        burnMax = Math.max(1, tag.getInt("burnMax"));
    }
}
