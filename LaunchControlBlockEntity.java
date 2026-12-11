package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Launch Control (docs/31): the console of an Orbital Launch Pad, a 5×5 of Launch Pad plating right beside it. Put a design's
 * parts in (hull plating, Flight Thrusters III, an energy core, heat shield tiles) and Build: the shuttle appears on the pad.
 * A shuttle parked on the pad is charged from the console's FE and fuelled from its Condensed Reiryoku Cells; its spent cells
 * come back out. Strip takes a parked, empty shuttle apart again.
 */
public class LaunchControlBlockEntity extends PowerBlockEntity {
    private Orbit.Design design = Orbit.Design.POD;
    private Orbit.Console.Status status = Orbit.Console.Status.NO_PAD;
    private int[] side;
    private ShuttleEntity docked;

    public LaunchControlBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.LAUNCH_CONTROL_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, Orbit.Console.SLOTS);
    }

    static Orbit.PadRules rules() {
        return DateALiveConfig.padRules();
    }

    static Orbit.DesignRules rules(Orbit.Design d) {
        return Orbit.rules(d, DateALiveConfig.podRules(), DateALiveConfig.cruiserRules());
    }

    // ================================================================================================================ the window
    @Override
    public Kind kind() {
        return Kind.LAUNCH;
    }

    @Override
    public List<SlotSpec> slots() {
        List<SlotSpec> out = new ArrayList<>();
        for (int i = 0; i < Orbit.Console.SLOTS; i++) out.add(new SlotSpec(i, Orbit.Console.AT[i][0], Orbit.Console.AT[i][1], i == Orbit.Console.EMPTIES));
        return out;
    }

    static Item thruster() {
        return DateALiveMod.MODULES.get("module_flight_3").get();
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        if (slot == Orbit.Console.HULL) return stack.is(DateALiveMod.SHUTTLE_HULL_PLATING.get());
        if (slot >= Orbit.Console.THRUSTER_0 && slot < Orbit.Console.THRUSTER_0 + 4) return stack.is(thruster());
        if (slot == Orbit.Console.CORE) return stack.is(DateALiveMod.SHUTTLE_ENERGY_CORE.get());
        if (slot == Orbit.Console.SHIELDS) return stack.is(DateALiveMod.HEAT_SHIELD_TILE.get());
        if (slot == Orbit.Console.CELLS) return stack.is(DateALiveMod.CONDENSED_REIRYOKU_CELL.get());
        return false;
    }

    public Orbit.Design design() {
        return design;
    }

    public Orbit.Console.Status consoleStatus() {
        return status;
    }

    /** What it holds toward a shuttle. */
    public Orbit.Parts parts() {
        int thrusters = 0;
        for (int i = 0; i < 4; i++) if (!inventory.getStackInSlot(Orbit.Console.THRUSTER_0 + i).isEmpty()) thrusters++;
        return new Orbit.Parts(inventory.getStackInSlot(Orbit.Console.HULL).getCount(), thrusters, inventory.getStackInSlot(Orbit.Console.CORE).getCount(),
                inventory.getStackInSlot(Orbit.Console.SHIELDS).getCount());
    }

    // ================================================================================================================ the pad
    /** Which side its pad is on ({dx, dz}), or null. */
    public int[] padSide() {
        if (this.level == null) return null;
        return Orbit.padSide((x, z) -> this.level.getBlockState(this.worldPosition.offset(x, 0, z)).is(DateALiveMod.LAUNCH_PAD.get()));
    }

    /** The pad's centre block. */
    BlockPos centre(int[] s) {
        int[] c = Orbit.padCentre(s);
        return this.worldPosition.offset(c[0], 0, c[1]);
    }

    AABB above(int[] s) {
        BlockPos c = centre(s);
        return new AABB(c.getX() - 2, c.getY() + 1, c.getZ() - 2, c.getX() + 3, c.getY() + 5, c.getZ() + 3);
    }

    /** The shuttle parked on its pad, or null. */
    public ShuttleEntity docked() {
        if (side == null || this.level == null) return null;
        List<ShuttleEntity> on = this.level.getEntitiesOfClass(ShuttleEntity.class, above(side), ShuttleEntity::isAlive);
        return on.isEmpty() ? null : on.get(0);
    }

    /** Whether blocks stand on the pad. */
    boolean blocked(int[] s) {
        BlockPos c = centre(s);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 1; dy <= 3; dy++) {
            if (!this.level.getBlockState(c.offset(dx, dy, dz)).canBeReplaced()) return true;
        }
        return false;
    }

    // ================================================================================================================ work
    @Override
    protected void tick() {
        if (side == null || this.level.getGameTime() % 20 == 0) side = padSide();
        if (side == null) {
            docked = null;
            status = Orbit.Console.Status.NO_PAD;
            return;
        }
        docked = docked();
        if (docked != null) {
            Orbit.DesignRules r = docked.rules();
            int give = Math.min(rules().chargePerTick(), Math.min(r.battery() - docked.battery(), energy.getEnergyStored()));
            if (give > 0) {
                energy.use(give);
                docked.setBattery(docked.battery() + give);
            }
            if (this.level.getGameTime() % 10 == 0) {
                ItemStack cells = inventory.getStackInSlot(Orbit.Console.CELLS);
                if (!cells.isEmpty() && docked.cells() < r.cellCapacity()) {
                    cells.shrink(1);
                    inventory.setStackInSlot(Orbit.Console.CELLS, cells);
                    docked.setCells(docked.cells() + 1);
                }
                ItemStack empty = new ItemStack(DateALiveMod.EMPTY_REIRYOKU_CELL.get());
                if (docked.empties() > 0 && output(Orbit.Console.EMPTIES, empty)) docked.setEmpties(docked.empties() - 1);
            }
            boolean full = docked.battery() >= r.battery() && (docked.cells() >= r.cellCapacity() || inventory.getStackInSlot(Orbit.Console.CELLS).isEmpty());
            status = full ? Orbit.Console.Status.FULL : Orbit.Console.Status.DOCKED;
        } else if (blocked(side)) {
            status = Orbit.Console.Status.BLOCKED;
        } else if (Orbit.missing(parts(), rules(design)) != null) {
            status = Orbit.Console.Status.NEEDS;
        } else if (energy.getEnergyStored() < rules().assembleFe()) {
            status = Orbit.Console.Status.NO_POWER;
        } else {
            status = Orbit.Console.Status.READY;
        }
        boolean on = docked != null && status == Orbit.Console.Status.DOCKED;
        if (getBlockState().hasProperty(PowerMachineBlock.ACTIVE) && getBlockState().getValue(PowerMachineBlock.ACTIVE) != on)
            this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, on), 3);
    }

    @Override
    public boolean button(ServerPlayer player, int id) {
        if (id == Orbit.Console.DESIGN) {
            if (docked != null) return false;
            design = Orbit.Design.of((design.ordinal() + 1) % Orbit.Design.values().length);
            setChanged();
            return true;
        }
        if (id != Orbit.Console.BUILD) return false;
        tick();
        if (docked != null) return strip(player);
        return build(player) == null;
    }

    /** Builds this design's shuttle on the pad; why not, or null. */
    public String build(ServerPlayer player) {
        if (status != Orbit.Console.Status.READY) {
            player.displayClientMessage(Component.literal("§c" + status.text), true);
            return status.text;
        }
        Orbit.DesignRules r = rules(design);
        inventory.getStackInSlot(Orbit.Console.HULL).shrink(r.hull());
        int t = r.thrusters();
        for (int i = 0; i < 4 && t > 0; i++) {
            if (!inventory.getStackInSlot(Orbit.Console.THRUSTER_0 + i).isEmpty()) {
                inventory.setStackInSlot(Orbit.Console.THRUSTER_0 + i, ItemStack.EMPTY);
                t--;
            }
        }
        inventory.getStackInSlot(Orbit.Console.CORE).shrink(1);
        inventory.getStackInSlot(Orbit.Console.SHIELDS).shrink(r.shields());
        energy.use(rules().assembleFe());
        EntityType<ShuttleEntity> type = design == Orbit.Design.CRUISER ? DateALiveMod.DROP_CRUISER.get() : DateALiveMod.RATATOSKR_POD.get();
        ShuttleEntity s = type.create(this.level);
        if (s == null) return "no shuttle";
        BlockPos c = centre(side);
        s.moveTo(c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, (float) Math.toDegrees(Math.atan2(-side[0], side[1])), 0);
        s.built(player.getUUID());
        this.level.addFreshEntity(s);
        this.level.playSound(null, c, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
        if (this.level instanceof ServerLevel sl) sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 1.5, c.getZ() + 0.5, 30, 1.2, 0.6, 1.2, 0.02);
        player.displayClientMessage(Component.literal("§b✦ " + design.title + " built. Park it here to charge and fuel it."), true);
        ModAdvancements.award(player, "shuttle_built");
        docked = s;
        setChanged();
        return null;
    }

    /** Takes the parked shuttle apart: its parts, cells and cargo back here (what doesn't fit drops). */
    public boolean strip(ServerPlayer player) {
        ShuttleEntity s = docked;
        if (s == null) return false;
        if (!s.getPassengers().isEmpty()) {
            player.displayClientMessage(Component.literal("§cEveryone out first"), true);
            return false;
        }
        Orbit.DesignRules r = s.rules();
        give(Orbit.Console.HULL, new ItemStack(DateALiveMod.SHUTTLE_HULL_PLATING.get(), r.hull()));
        for (int i = 0; i < r.thrusters(); i++) {
            ItemStack th = new ItemStack(thruster());
            boolean put = false;
            for (int k = 0; k < 4 && !put; k++) {
                if (inventory.getStackInSlot(Orbit.Console.THRUSTER_0 + k).isEmpty()) {
                    inventory.setStackInSlot(Orbit.Console.THRUSTER_0 + k, th);
                    put = true;
                }
            }
            if (!put) drop(th);
        }
        give(Orbit.Console.CORE, new ItemStack(DateALiveMod.SHUTTLE_ENERGY_CORE.get()));
        give(Orbit.Console.SHIELDS, new ItemStack(DateALiveMod.HEAT_SHIELD_TILE.get(), r.shields()));
        give(Orbit.Console.CELLS, new ItemStack(DateALiveMod.CONDENSED_REIRYOKU_CELL.get(), s.cells()));
        if (s.empties() > 0) drop(new ItemStack(DateALiveMod.EMPTY_REIRYOKU_CELL.get(), s.empties()));
        for (ItemStack c : s.cargo().removeAllItems()) drop(c);
        s.discard();
        docked = null;
        player.displayClientMessage(Component.literal("§7Shuttle taken apart; its parts are in the console."), true);
        setChanged();
        return true;
    }

    void give(int slot, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack in = inventory.getStackInSlot(slot);
        if (in.isEmpty()) {
            int n = Math.min(stack.getCount(), stack.getMaxStackSize());
            inventory.setStackInSlot(slot, stack.copyWithCount(n));
            stack.shrink(n);
        } else if (ItemStack.isSameItemSameComponents(in, stack)) {
            int n = Math.min(stack.getCount(), in.getMaxStackSize() - in.getCount());
            in.grow(n);
            inventory.setStackInSlot(slot, in);
            stack.shrink(n);
        }
        if (!stack.isEmpty()) drop(stack);
    }

    void drop(ItemStack s) {
        Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1, this.worldPosition.getZ() + 0.5, s);
    }

    /** 6 the design, 7 a shuttle docked, 8 its battery (percent), 9 its cells, 10 how many it carries, 11-14 the parts here. */
    @Override
    protected int extra(int index) {
        Orbit.Parts p = parts();
        return switch (index) {
            case 6 -> design.ordinal();
            case 7 -> docked != null ? 1 : 0;
            case 8 -> docked != null ? Orbit.percent(docked.battery(), docked.rules().battery()) : 0;
            case 9 -> docked != null ? docked.cells() : 0;
            case 10 -> docked != null ? docked.rules().cellCapacity() : 0;
            case 11 -> p.hull();
            case 12 -> p.thrusters();
            case 13 -> p.core();
            case 14 -> p.shields();
            default -> 0;
        };
    }

    @Override
    protected int status() {
        return status.ordinal();
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("design", design.ordinal());
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        design = Orbit.Design.of(tag.getInt("design"));
    }
}
