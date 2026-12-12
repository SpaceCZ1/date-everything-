package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.UUID;

/**
 * What the power blocks share: their FE (PowerEnergy), their slots (and what hoppers may do with them), who placed them, the
 * numbers their window shows (one window for all of them, PowerScreen, laid out by Kind), sending power to the blocks around
 * them, and saving. Each kind says what it does on its tick.
 */
public abstract class PowerBlockEntity extends BlockEntity {
    /** The window's numbers: 0-3 the power (two halves each), 4 the kind, 5 the status, 6 on: the kind's own. */
    public static final int DATA_COUNT = 24;

    /** The windows, by what they show. */
    public enum Kind {
        GEOTHERMAL("Geothermal Plant"), BATTERY("Battery Bank"), ELECTROLYZER("Electrolyzer"), PROCESSOR("Chemical Processor"), FUEL_CELL("Fuel Cell Stack"),
        RELAY("Orbital Relay"), FUSION("Fusion Reactor"), BASE_CORE("Base Core"), SHIELD("Territory Shield"), TURRET("Reiryoku Turret"),
        SHELTER("Spacequake Shelter"), SURGERY("Neural Surgery Station"),
        CONDENSER("Reiryoku Condenser"), LAUNCH("Launch Control"), ATMOSPHERE("Atmosphere Generator");

        public final String title;

        Kind(String title) {
            this.title = title;
        }

        public static Kind of(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : GEOTHERMAL;
        }
    }

    /** A slot in the window: its index in the inventory, where it is, and whether it only gives things out. */
    public record SlotSpec(int index, int x, int y, boolean output) {}

    public final PowerEnergy energy;
    public final ItemStackHandler inventory;
    public final IItemHandler automation;
    protected UUID owner;

    public final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return data(index);
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    protected PowerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int maxInput, int maxOutput, int slots) {
        super(type, pos, state);
        this.energy = new PowerEnergy(capacity, maxInput, maxOutput, this::setChanged);
        this.inventory = new ItemStackHandler(Math.max(0, slots)) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return !isOutput(slot) && mayInsert(slot, stack);
            }
        };
        this.automation = new Automation();
    }

    // ================================================================================================================ what a kind says
    /** Its window (null: it has none, and right-clicking it says how it's doing). */
    public Kind kind() {
        return null;
    }

    /** Placed by someone (after its owner is set): what the kind does about it. */
    public void placed(net.minecraft.world.entity.LivingEntity by) {}

    /** What right-clicking it says, for one with no window. */
    public String statusLine() {
        return "";
    }

    /** The window's slots. */
    public List<SlotSpec> slots() {
        return List.of();
    }

    /** Whether a slot only gives things out. */
    public boolean isOutput(int slot) {
        for (SlotSpec s : slots()) if (s.index() == slot) return s.output();
        return false;
    }

    /** Whether this may go into that slot. */
    public boolean mayInsert(int slot, ItemStack stack) {
        return false;
    }

    /** A window button (from clickMenuButton); true if it did something. */
    public boolean button(ServerPlayer player, int id) {
        return false;
    }

    /** Its power for others on that side (null: none there). */
    public IEnergyStorage energyFor(Direction side) {
        return energy.getMaxEnergyStored() > 0 ? energy : null;
    }

    /** Its fluids for others on that side (null: none). */
    public IFluidHandler fluidFor(Direction side) {
        return null;
    }

    /** The kind's numbers from 6 on. */
    protected int extra(int index) {
        return 0;
    }

    /** The status's number (its enum's ordinal). */
    protected int status() {
        return 0;
    }

    protected abstract void tick();

    // ================================================================================================================ shared
    public static int lo(long v) {
        return (int) (v & 0xFFFF);
    }

    public static int hi(long v) {
        return (int) ((v >>> 16) & 0xFFFF);
    }

    /** The power shown: the FE itself (a battery bank shows thousands). */
    protected long shownEnergy() {
        return energy.getEnergyStored();
    }

    protected long shownCapacity() {
        return energy.getMaxEnergyStored();
    }

    protected int data(int index) {
        Kind k = kind();
        return switch (index) {
            case 0 -> lo(shownEnergy());
            case 1 -> hi(shownEnergy());
            case 2 -> lo(shownCapacity());
            case 3 -> hi(shownCapacity());
            case 4 -> k == null ? 0 : k.ordinal();
            case 5 -> status();
            default -> extra(index);
        };
    }

    public void serverTick() {
        if (this.level == null || this.level.isClientSide()) return;
        tick();
    }

    public UUID owner() {
        return owner;
    }

    public void setOwner(UUID who) {
        this.owner = who;
        setChanged();
    }

    /** Its owner, if they're online. */
    public ServerPlayer ownerPlayer() {
        if (owner == null || !(this.level instanceof ServerLevel sl) || sl.getServer() == null) return null;
        return sl.getServer().getPlayerList().getPlayer(owner);
    }

    /** Right-clicked: its window, or how it's doing. */
    public void use(ServerPlayer player) {
        if (owner == null) setOwner(player.getUUID());
        Kind k = kind();
        if (k == null) {
            player.displayClientMessage(Component.literal(statusLine()), true);
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new PowerMenu(id, inv, this, this.dataAccess), Component.literal(k.title)), this.worldPosition);
    }

    /** Sends up to {@code max} FE to the blocks around it that take power, shared fairly among them (Power.share); returns what went. */
    protected int pushEnergy(int max) {
        int left = Math.min(max, energy.getEnergyStored());
        if (left <= 0 || this.level == null) return 0;
        List<IEnergyStorage> takers = new java.util.ArrayList<>();
        int[] wants = new int[6];
        for (Direction d : Direction.values()) {
            IEnergyStorage other = this.level.getCapability(Capabilities.EnergyStorage.BLOCK, this.worldPosition.relative(d), d.getOpposite());
            if (other == null || other == energy || !other.canReceive()) continue;
            int want = other.receiveEnergy(left, true);
            if (want <= 0) continue;
            wants[takers.size()] = want;
            takers.add(other);
        }
        if (takers.isEmpty()) return 0;
        int[] share = Power.share(left, java.util.Arrays.copyOf(wants, takers.size()));
        int sent = 0;
        for (int i = 0; i < takers.size(); i++) {
            if (share[i] <= 0) continue;
            int got = takers.get(i).receiveEnergy(share[i], false);
            energy.use(got);
            sent += got;
        }
        return sent;
    }

    /** Sends up to {@code max} FE into the block at {@code at} (seen from {@code side}); returns what went. */
    protected int pushTo(BlockPos at, Direction side, int max) {
        int left = Math.min(max, energy.getEnergyStored());
        if (left <= 0 || this.level == null) return 0;
        IEnergyStorage other = this.level.getCapability(Capabilities.EnergyStorage.BLOCK, at, side);
        if (other == null || other == energy || !other.canReceive()) return 0;
        int got = other.receiveEnergy(left, false);
        energy.use(got);
        return got;
    }

    /** Fills up to {@code amount} mB of water from the fluid blocks around it (pipes, tanks); returns what came. */
    protected int pullWater(net.neoforged.neoforge.fluids.capability.templates.FluidTank tank, int amount) {
        if (this.level == null || amount <= 0) return 0;
        int got = 0;
        for (Direction d : Direction.values()) {
            int want = Math.min(amount - got, tank.getSpace());
            if (want <= 0) break;
            IFluidHandler other = this.level.getCapability(Capabilities.FluidHandler.BLOCK, this.worldPosition.relative(d), d.getOpposite());
            if (other == null || other == tank) continue;
            net.neoforged.neoforge.fluids.FluidStack drawn = other.drain(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, want),
                    IFluidHandler.FluidAction.EXECUTE);
            if (drawn.isEmpty()) continue;
            got += tank.fill(drawn, IFluidHandler.FluidAction.EXECUTE);
        }
        return got;
    }

    /** Puts a stack into an output slot (all of it, or nothing); true if it went. */
    protected boolean output(int slot, ItemStack stack) {
        if (stack.isEmpty()) return true;
        ItemStack in = inventory.getStackInSlot(slot);
        if (in.isEmpty()) {
            inventory.setStackInSlot(slot, stack.copy());
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(in, stack) || in.getCount() + stack.getCount() > in.getMaxStackSize()) return false;
        in.grow(stack.getCount());
        inventory.setStackInSlot(slot, in);
        return true;
    }

    /** Whether a stack would fit in an output slot. */
    protected boolean fits(int slot, ItemStack stack) {
        ItemStack in = inventory.getStackInSlot(slot);
        return in.isEmpty() || ItemStack.isSameItemSameComponents(in, stack) && in.getCount() + stack.getCount() <= in.getMaxStackSize();
    }

    /** Broken: what's in it drops, and it leaves the indexes. */
    public void broken(Level level, BlockPos pos) {
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (!s.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), s);
        }
    }

    /** Tells its owner (if they're near). */
    protected void tell(String text, boolean bar) {
        ServerPlayer p = ownerPlayer();
        if (p != null && p.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) < 64 * 64) {
            p.displayClientMessage(Component.literal(text), bar);
        }
    }

    // ================================================================================================================ saving
    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", energy.getEnergyStored());
        if (inventory.getSlots() > 0) tag.put("inventory", inventory.serializeNBT(registries));
        if (owner != null) tag.putUUID("owner", owner);
        save(tag, registries);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.set(tag.getInt("energy"));
        if (tag.contains("inventory") && inventory.getSlots() > 0) inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        load(tag, registries);
    }

    /** The kind's own things to save. */
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {}

    protected void load(CompoundTag tag, HolderLookup.Provider registries) {}

    /** Hoppers: they put things in where they may go, and take things out of the output slots only. */
    private final class Automation implements IItemHandler {
        @Override
        public int getSlots() {
            return inventory.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isOutput(slot) ? stack : inventory.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return isOutput(slot) ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !isOutput(slot) && mayInsert(slot, stack);
        }
    }
}
