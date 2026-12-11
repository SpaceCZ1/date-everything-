package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Reiryoku Conduit networks. Conduits joined face to face make one; it touches the Reiryoku blocks around them (ReiryokuNode).
 * A turret beside a conduit draws through it: from the placed containers on the network first, then from the Fissure Extractors.
 * A network moves at most the config's rate a tick. Networks are worked out when first used and forgotten when a conduit (or a
 * block beside one) changes.
 */
public final class ReiryokuNet {
    private ReiryokuNet() {}

    public static final class Network {
        public final Set<BlockPos> members;
        public final List<BlockPos> ends;
        long tick = Long.MIN_VALUE;
        int used;

        Network(Set<BlockPos> members, List<BlockPos> ends) {
            this.members = members;
            this.ends = ends;
        }

        int budget(long now, int rate) {
            if (tick != now) {
                tick = now;
                used = 0;
            }
            return Math.max(0, rate - used);
        }
    }

    /** The server's networks, by level (weak: a level that's gone is forgotten). Only ever the server's levels, and only one thread at a time. */
    private static final Map<Level, Map<BlockPos, Network>> NETS = new WeakHashMap<>();

    public static void invalidate(Level level) {
        if (level == null || level.isClientSide()) return;             // the client's copy of the world never shares the server's cache (docs/38)
        synchronized (NETS) {
            NETS.remove(level);
        }
    }

    public static boolean conduit(Level level, BlockPos at) {
        return level.getBlockState(at).getBlock() instanceof ConduitBlock;
    }

    public static Network network(Level level, BlockPos at) {
        if (!conduit(level, at)) return null;
        if (level.isClientSide()) return build(level, at);    // worked out, never kept, on the client
        synchronized (NETS) {
            Map<BlockPos, Network> known = NETS.computeIfAbsent(level, k -> new HashMap<>());
            Network n = known.get(at);
            if (n != null) return n;
            n = build(level, at);
            for (BlockPos p : n.members) known.put(p, n);
            return n;
        }
    }

    static Network build(Level level, BlockPos start) {
        int max = Math.max(1, DateALiveConfig.conduitRules().maxNetwork());
        Set<BlockPos> members = new HashSet<>();
        Set<BlockPos> ends = new LinkedHashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        members.add(start.immutable());
        queue.add(start.immutable());
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d).immutable();
                if (conduit(level, q)) {
                    if (members.size() < max && members.add(q)) queue.add(q);
                } else if (level.getBlockEntity(q) instanceof ReiryokuNode) {
                    ends.add(q);
                }
            }
        }
        return new Network(members, new ArrayList<>(ends));
    }

    /** Reiryoku drawn through the conduit at {@code conduit} by the block at {@code to}: up to {@code amount}; what came. */
    public static int draw(Level level, BlockPos conduit, BlockPos to, int amount) {
        Network n = network(level, conduit);
        if (n == null || amount <= 0) return 0;
        int budget = Math.min(amount, n.budget(level.getGameTime(), Math.max(1, DateALiveConfig.conduitRules().rate())));
        if (budget <= 0) return 0;
        int got = 0;
        for (int pass = 0; pass < 2 && got < budget; pass++) {
            for (BlockPos e : n.ends) {
                if (e.equals(to) || got >= budget) continue;
                if (!(level.getBlockEntity(e) instanceof ReiryokuNode node) || node.isStore() != (pass == 0)) continue;
                got += node.giveReiryoku(budget - got, false);
            }
        }
        n.used += got;
        return got;
    }

    /** Draws up to {@code amount} for the block at {@code pos} through the conduits beside it (each network once). */
    public static int drawAround(Level level, BlockPos pos, int amount) {
        int got = 0;
        Set<Network> seen = new HashSet<>();
        for (Direction d : Direction.values()) {
            if (got >= amount) break;
            BlockPos at = pos.relative(d);
            Network n = network(level, at);
            if (n == null || !seen.add(n)) continue;
            got += draw(level, at, pos, amount - got);
        }
        return got;
    }

    /** What a network could give now (the window's "on the network"). */
    public static int available(Level level, BlockPos pos) {
        int total = 0;
        Set<Network> seen = new HashSet<>();
        for (Direction d : Direction.values()) {
            Network n = network(level, pos.relative(d));
            if (n == null || !seen.add(n)) continue;
            for (BlockPos e : n.ends) {
                if (!e.equals(pos) && level.getBlockEntity(e) instanceof ReiryokuNode node) total += node.giveReiryoku(Integer.MAX_VALUE / 4, true);
            }
        }
        return total;
    }
}
