package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A battery bank: the Battery Controller, and the Battery Cells and Battery Ports joined to it face to face, in any shape
 * (Power.joined). The cells set how much it holds (BatteryRules); power goes in through input ports and out through output ports
 * (sneak-right-click a port to switch it), each up to portRate a tick. What it holds can pass the int limit, so it's kept as a
 * long here. Breaking the controller loses what's stored; taking cells away loses what no longer fits.
 */
public class BatteryControllerBlockEntity extends PowerBlockEntity {
    private long stored, capacity;
    private int basic, advanced, quantum;
    private final List<BlockPos> ports = new ArrayList<>();
    private final Set<BlockPos> members = new HashSet<>();
    private boolean checked, awarded, twoControllers;
    /** What each port moved this tick, and the last second's totals in and out. */
    private final Map<BlockPos, Integer> portUsed = new HashMap<>();
    private long portTick = Long.MIN_VALUE;
    private long inSecond, outSecond;
    private int inRate, outRate;

    public BatteryControllerBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.BATTERY_CONTROLLER_BE.get(), pos, state, 0, 0, 0, 0);
    }

    static Power.BatteryRules rules() {
        return DateALiveConfig.batteryRules();
    }

    public long stored() { return stored; }
    public long capacity() { return capacity; }
    public List<BlockPos> ports() { return ports; }
    public int[] cells() { return new int[]{basic, advanced, quantum}; }

    public void setStored(long v) {
        stored = Math.max(0, Math.min(capacity, v));
        setChanged();
    }

    static boolean part(Block b) {
        return b == DateALiveMod.BATTERY_CELL.get() || b == DateALiveMod.ADVANCED_BATTERY_CELL.get() || b == DateALiveMod.QUANTUM_BATTERY_CELL.get()
                || b == DateALiveMod.BATTERY_PORT.get();
    }

    /** Looks at its cells and ports now. */
    public void refresh() {
        checked = true;
        BlockPos o = this.worldPosition;
        List<int[]> joined = Power.joined(new int[]{o.getX(), o.getY(), o.getZ()},
                p -> part(this.level.getBlockState(new BlockPos(p[0], p[1], p[2])).getBlock()), Math.max(1, rules().maxBlocks()));
        PowerIndex.unport(this.level, o);
        ports.clear();
        members.clear();
        basic = advanced = quantum = 0;
        for (int[] p : joined) {
            BlockPos at = new BlockPos(p[0], p[1], p[2]);
            members.add(at);
            Block b = this.level.getBlockState(at).getBlock();
            if (b == DateALiveMod.BATTERY_CELL.get()) basic++;
            else if (b == DateALiveMod.ADVANCED_BATTERY_CELL.get()) advanced++;
            else if (b == DateALiveMod.QUANTUM_BATTERY_CELL.get()) quantum++;
            else {
                ports.add(at);
                PowerIndex.port(this.level, at, o);
            }
        }
        // another controller touching the same cells would count them twice: neither works then
        twoControllers = false;
        for (BlockPos m : members) {
            for (Direction d : Direction.values()) {
                BlockPos n = m.relative(d);
                if (!n.equals(o) && this.level.getBlockState(n).is(DateALiveMod.BATTERY_CONTROLLER.get())) twoControllers = true;
            }
        }
        if (twoControllers) {
            PowerIndex.unport(this.level, o);
            ports.clear();
        }
        capacity = twoControllers ? 0 : Power.batteryCapacity(basic, advanced, quantum, rules());
        if (stored > capacity) stored = capacity;
        setChanged();
    }

    public boolean twoControllers() { return twoControllers; }

    static boolean outputPort(BlockState s) {
        return s.hasProperty(BatteryPortBlock.OUTPUT) && s.getValue(BatteryPortBlock.OUTPUT);
    }

    /** How much a port may still move this tick. */
    int portRoom(BlockPos port) {
        long now = this.level.getGameTime();
        if (portTick != now) {
            portTick = now;
            portUsed.clear();
        }
        return Math.max(0, rules().portRate() - portUsed.getOrDefault(port, 0));
    }

    void portMoved(BlockPos port, int amount) {
        portUsed.merge(port, amount, Integer::sum);
    }

    /** Power going in through a port (input ports only); what it took. */
    int receive(BlockPos port, int amount, boolean simulate) {
        if (outputPort(this.level.getBlockState(port)) || amount <= 0) return 0;
        int got = (int) Math.min(Math.min(amount, portRoom(port)), capacity - stored);
        if (got <= 0) return 0;
        if (!simulate) {
            stored += got;
            portMoved(port, got);
            inSecond += got;
            setChanged();
        }
        return got;
    }

    /** Power drawn out through a port (output ports only). */
    int extract(BlockPos port, int amount, boolean simulate) {
        if (!outputPort(this.level.getBlockState(port)) || amount <= 0) return 0;
        int got = (int) Math.min(Math.min(amount, portRoom(port)), stored);
        if (got <= 0) return 0;
        if (!simulate) {
            stored -= got;
            portMoved(port, got);
            outSecond += got;
            setChanged();
        }
        return got;
    }

    /** What a Battery Port is to the blocks around it (null: it belongs to no bank). */
    public static IEnergyStorage forPort(Level level, BlockPos port) {
        BlockPos c = PowerIndex.controllerOf(level, port);
        if (c == null || !(level.getBlockEntity(c) instanceof BatteryControllerBlockEntity bank)) return null;
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                return bank.receive(port, toReceive, simulate);
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                return bank.extract(port, toExtract, simulate);
            }

            @Override
            public int getEnergyStored() {
                return (int) Math.min(Integer.MAX_VALUE, bank.stored);
            }

            @Override
            public int getMaxEnergyStored() {
                return (int) Math.min(Integer.MAX_VALUE, bank.capacity);
            }

            @Override
            public boolean canExtract() {
                return outputPort(level.getBlockState(port));
            }

            @Override
            public boolean canReceive() {
                return !outputPort(level.getBlockState(port));
            }
        };
    }

    @Override
    protected void tick() {
        if (!checked || this.level.getGameTime() % 40 == 0) refresh();
        // output ports send to whatever is around them (never into the bank itself)
        for (BlockPos port : ports) {
            if (!outputPort(this.level.getBlockState(port))) continue;
            for (Direction d : Direction.values()) {
                BlockPos at = port.relative(d);
                if (members.contains(at) || at.equals(this.worldPosition)) continue;
                int room = (int) Math.min(portRoom(port), stored);
                if (room <= 0) break;
                IEnergyStorage other = this.level.getCapability(Capabilities.EnergyStorage.BLOCK, at, d.getOpposite());
                if (other == null || !other.canReceive()) continue;
                int got = other.receiveEnergy(room, false);
                if (got <= 0) continue;
                stored -= got;
                portMoved(port, got);
                outSecond += got;
                setChanged();
            }
        }
        if (this.level.getGameTime() % 20 == 0) {
            inRate = (int) (inSecond / 20);
            outRate = (int) (outSecond / 20);
            inSecond = outSecond = 0;
            if (!awarded && capacity >= 1_000_000L && !ports.isEmpty()) {
                ServerPlayer p = ownerPlayer();
                if (p != null) {
                    ModAdvancements.award(p, "battery_bank");
                    awarded = true;
                }
            }
        }
    }

    @Override
    public void broken(Level level, BlockPos pos) {
        PowerIndex.unport(level, pos);
        super.broken(level, pos);
    }

    @Override
    public IEnergyStorage energyFor(Direction side) {
        return null;
    }

    @Override
    public Kind kind() {
        return Kind.BATTERY;
    }

    @Override
    public void use(ServerPlayer player) {
        refresh();
        super.use(player);
    }

    @Override
    protected long shownEnergy() {
        return stored / 1000;
    }

    @Override
    protected long shownCapacity() {
        return capacity / 1000;
    }

    @Override
    protected int status() {
        return twoControllers ? 3 : basic + advanced + quantum == 0 ? 0 : ports.isEmpty() ? 1 : 2;
    }

    @Override
    protected int extra(int i) {
        return switch (i) {
            case 6 -> basic;
            case 7 -> advanced;
            case 8 -> quantum;
            case 9 -> ports.size();
            case 10 -> lo(inRate);
            case 11 -> hi(inRate);
            case 12 -> lo(outRate);
            case 13 -> hi(outRate);
            default -> 0;
        };
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("stored", stored);
        tag.putLong("capacity", capacity);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        stored = tag.getLong("stored");
        capacity = tag.getLong("capacity");
    }
}
