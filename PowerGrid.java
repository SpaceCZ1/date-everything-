package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Cable and pipe networks. Cables joined face to face make one network (pipes another), whatever their tiers; it moves at most
 * its slowest line's rate a tick (Power.networkRate). Whatever goes into a network (a generator pushing power, a pump pushing
 * water, another mod's machine) is shared at once among the blocks it touches that take it (Power.share), never back to where
 * it came from; a block drawing from a pipe network gets fluid from the tanks and pumps it touches. Networks are worked out
 * when first used and forgotten when any cable or pipe (or a block beside one) changes.
 */
public final class PowerGrid {
    private PowerGrid() {}

    /** A block a network touches, and the face of it the network meets. */
    public record End(BlockPos pos, Direction side) {}

    public static final class Network {
        public final boolean fluid;
        public final Set<BlockPos> members;
        public final List<End> ends;
        public final int rate;
        long tick = Long.MIN_VALUE;
        int used;
        boolean busy;

        Network(boolean fluid, Set<BlockPos> members, List<End> ends, int rate) {
            this.fluid = fluid;
            this.members = members;
            this.ends = ends;
            this.rate = rate;
        }

        /** What it can still move this tick. */
        int budget(long now) {
            if (tick != now) {
                tick = now;
                used = 0;
            }
            return Math.max(0, rate - used);
        }
    }

    /** The server's networks, by level (weak: a level that's gone is forgotten). Only ever the server's levels, and only one thread at a time. */
    private static final Map<Level, Map<BlockPos, Network>> NETS = new WeakHashMap<>();

    static Power.CableRules rules() {
        return DateALiveConfig.cableRules();
    }

    /** A cable or pipe (or a block beside one) changed: the networks are worked out again when next used. */
    public static void invalidate(Level level) {
        if (level == null || level.isClientSide()) return;             // the client's copy of the world never shares the server's cache (docs/38)
        synchronized (NETS) {
            NETS.remove(level);
        }
    }

    static CableBlock line(BlockState s) {
        return s.getBlock() instanceof CableBlock c ? c : null;
    }

    /** The network a cable or pipe is part of (null: it isn't one). */
    public static Network network(Level level, BlockPos at) {
        CableBlock start = line(level.getBlockState(at));
        if (start == null) return null;
        if (level.isClientSide()) return build(level, at, start);    // worked out, never kept, on the client
        synchronized (NETS) {
            Map<BlockPos, Network> known = NETS.computeIfAbsent(level, k -> new HashMap<>());
            Network n = known.get(at);
            if (n != null) return n;
            n = build(level, at, start);
            for (BlockPos p : n.members) known.put(p, n);
            return n;
        }
    }

    static Network build(Level level, BlockPos start, CableBlock first) {
        int max = Math.max(1, rules().maxNetwork());
        Set<BlockPos> members = new HashSet<>();
        List<Power.Line> lines = new ArrayList<>();
        Map<BlockPos, End> ends = new LinkedHashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start.immutable());
        members.add(start.immutable());
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            CableBlock c = line(level.getBlockState(p));
            if (c == null) continue;
            lines.add(c.line);
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                CableBlock other = line(level.getBlockState(q));
                if (other != null && first.line.joins(other.line)) {
                    if (members.size() < max && members.add(q.immutable())) queue.add(q.immutable());
                } else if (!level.getBlockState(q).isAir()) {
                    ends.putIfAbsent(q.immutable(), new End(q.immutable(), d.getOpposite()));
                }
            }
        }
        for (BlockPos m : members) ends.remove(m);
        return new Network(first.line.fluid, members, new ArrayList<>(ends.values()), Power.networkRate(lines, rules()));
    }

    // ================================================================================================================ power
    /** Power going into the cable at {@code cable} from {@code from} (null: from nowhere in particular): shared out; what was taken. */
    public static int sendEnergy(Level level, BlockPos cable, BlockPos from, int amount, boolean simulate) {
        Network n = network(level, cable);
        if (n == null || n.fluid || n.busy || amount <= 0) return 0;
        int budget = Math.min(amount, n.budget(level.getGameTime()));
        if (budget <= 0) return 0;
        n.busy = true;
        try {
            List<IEnergyStorage> takers = new ArrayList<>();
            List<Integer> wants = new ArrayList<>();
            for (End e : n.ends) {
                if (e.pos().equals(from)) continue;
                IEnergyStorage h = level.getCapability(Capabilities.EnergyStorage.BLOCK, e.pos(), e.side());
                if (h == null || !h.canReceive()) continue;
                int want = h.receiveEnergy(budget, true);
                if (want <= 0) continue;
                takers.add(h);
                wants.add(want);
            }
            int[] share = Power.share(budget, wants.stream().mapToInt(Integer::intValue).toArray());
            int moved = 0;
            for (int i = 0; i < takers.size(); i++) {
                if (share[i] <= 0) continue;
                moved += simulate ? share[i] : takers.get(i).receiveEnergy(share[i], false);
            }
            if (!simulate) n.used += moved;
            return moved;
        } finally {
            n.busy = false;
        }
    }

    /** What a cable is to the blocks around it: it takes power in and passes it on; it holds none. */
    public static IEnergyStorage energy(Level level, BlockPos pos, Direction side) {
        BlockPos from = side == null ? null : pos.relative(side);
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                return sendEnergy(level, pos, from, toReceive, simulate);
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                return 0;
            }

            @Override
            public int getMaxEnergyStored() {
                Network n = network(level, pos);
                return n == null ? 0 : n.rate;
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        };
    }

    // ================================================================================================================ fluids
    /** Fluid going into the pipe at {@code pipe} from {@code from}: shared out among what takes it; what was taken. */
    public static int fill(Level level, BlockPos pipe, BlockPos from, FluidStack stack, IFluidHandler.FluidAction action) {
        Network n = network(level, pipe);
        if (n == null || !n.fluid || n.busy || stack == null || stack.isEmpty()) return 0;
        int budget = Math.min(stack.getAmount(), n.budget(level.getGameTime()));
        if (budget <= 0) return 0;
        n.busy = true;
        try {
            List<IFluidHandler> takers = new ArrayList<>();
            List<Integer> wants = new ArrayList<>();
            for (End e : n.ends) {
                if (e.pos().equals(from)) continue;
                IFluidHandler h = level.getCapability(Capabilities.FluidHandler.BLOCK, e.pos(), e.side());
                if (h == null) continue;
                int want = h.fill(stack.copyWithAmount(budget), IFluidHandler.FluidAction.SIMULATE);
                if (want <= 0) continue;
                takers.add(h);
                wants.add(want);
            }
            int[] share = Power.share(budget, wants.stream().mapToInt(Integer::intValue).toArray());
            int moved = 0;
            for (int i = 0; i < takers.size(); i++) {
                if (share[i] <= 0) continue;
                moved += action.simulate() ? share[i] : takers.get(i).fill(stack.copyWithAmount(share[i]), IFluidHandler.FluidAction.EXECUTE);
            }
            if (action.execute()) n.used += moved;
            return moved;
        } finally {
            n.busy = false;
        }
    }

    /** Fluid drawn from the pipe at {@code pipe} by {@code to}: from the tanks and pumps it touches (any fluid if {@code like} is null). */
    public static FluidStack drain(Level level, BlockPos pipe, BlockPos to, FluidStack like, int amount, IFluidHandler.FluidAction action) {
        Network n = network(level, pipe);
        if (n == null || !n.fluid || n.busy || amount <= 0) return FluidStack.EMPTY;
        int budget = Math.min(amount, n.budget(level.getGameTime()));
        if (budget <= 0) return FluidStack.EMPTY;
        n.busy = true;
        try {
            FluidStack got = FluidStack.EMPTY;
            for (End e : n.ends) {
                if (e.pos().equals(to)) continue;
                int need = budget - got.getAmount();
                if (need <= 0) break;
                IFluidHandler h = level.getCapability(Capabilities.FluidHandler.BLOCK, e.pos(), e.side());
                if (h == null) continue;
                FluidStack kind = got.isEmpty() ? like : got;
                FluidStack d = kind == null || kind.isEmpty() ? h.drain(need, action) : h.drain(kind.copyWithAmount(need), action);
                if (d.isEmpty()) continue;
                if (got.isEmpty()) got = d.copy();
                else if (FluidStack.isSameFluidSameComponents(got, d)) got.grow(d.getAmount());
            }
            if (action.execute()) n.used += got.getAmount();
            return got;
        } finally {
            n.busy = false;
        }
    }

    /** What a pipe is to the blocks around it: it passes fluid on and lets them draw from the network; it holds none. */
    public static IFluidHandler fluid(Level level, BlockPos pos, Direction side) {
        BlockPos other = side == null ? null : pos.relative(side);
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return 1;
            }

            @Override
            public FluidStack getFluidInTank(int tank) {
                return FluidStack.EMPTY;
            }

            @Override
            public int getTankCapacity(int tank) {
                Network n = network(level, pos);
                return n == null ? 0 : n.rate;
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                return true;
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return PowerGrid.fill(level, pos, other, resource, action);
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return resource == null || resource.isEmpty() ? FluidStack.EMPTY : PowerGrid.drain(level, pos, other, resource, resource.getAmount(), action);
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return PowerGrid.drain(level, pos, other, null, maxDrain, action);
            }
        };
    }
}
