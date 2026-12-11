package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

/**
 * Carves big holes (Keshet, Paverschlev, Jerez, spacequakes) over several ticks instead of in ONE tick.
 *
 * FIX: those abilities looped over up to 350,000 positions and changed up to 180,000 blocks inside a single tick, each
 * with full neighbour updates, and never checked whether the chunk was loaded (so they could also force the server to
 * generate chunks). The server froze for seconds. Now:
 *  - the work is queued and every tick only gets a small time budget (BUDGET_NANOS),
 *  - the hole grows from the middle outwards, which also looks better,
 *  - chunks that are not loaded are skipped, never loaded,
 *  - blocks are changed without neighbour updates (flags 18), and only the blocks on the rim of the hole are told about
 *    it afterwards (so sand, gravel and water next to the hole still react).
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class BlockCarver {
    private BlockCarver() {}

    /** Decides what a block inside the hole becomes. Return null to leave the block alone. */
    @FunctionalInterface
    public interface Decider {
        BlockState decide(BlockPos pos, BlockState current, double distSq, RandomSource random);
    }

    /** At most this much time per tick (10 ms of the 50 ms a tick has) is spent on carving, shared by all holes. */
    private static final long BUDGET_NANOS = 10_000_000L;
    private static final int MAX_JOBS = 32;
    private static final List<Job> JOBS = new ArrayList<>();

    /** Carves with your own rule. The hole is every position with dx*dx + yScale*dy*dy + dz*dz <= radius*radius. */
    public static void schedule(ServerLevel level, BlockPos center, int radius, double yScale, Decider decider) {
        schedule(level, center, radius, yScale, decider, null);
    }

    /** ...and runs {@code onDone} when the hole is finished (right away if too many holes are being carved to take this one). */
    public static void schedule(ServerLevel level, BlockPos center, int radius, double yScale, Decider decider, Runnable onDone) {
        if (JOBS.size() >= MAX_JOBS) {
            if (onDone != null) onDone.run();
            return;
        }
        Job job = new Job(level, center.immutable(), Math.max(0, Math.min(radius, 63)), yScale, decider);
        job.onDone = onDone;
        JOBS.add(job);
    }

    /**
     * The "organic crater" the abilities used: everything inside the inner part is removed, the outer part is jagged.
     * Bedrock and other unbreakable blocks stay.
     * @param solidFraction how much of the radius is removed completely (0.75 = the inner 75%)
     */
    public static void scheduleCrater(ServerLevel level, BlockPos center, int radius, double yScale, double solidFraction) {
        double threshold = radius * solidFraction;
        schedule(level, center, radius, yScale, (pos, state, distSq, random) -> {
            if (state.getDestroySpeed(level, pos) < 0 || state.getBlock() == Blocks.BEDROCK) return null;
            double dist = Math.sqrt(distSq);
            if (dist < threshold || random.nextDouble() < (radius - dist) / (radius - threshold)) {
                return Blocks.AIR.defaultBlockState();
            }
            return null;
        });
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (JOBS.isEmpty()) return;

        long deadline = System.nanoTime() + BUDGET_NANOS;
        Iterator<Job> iterator = JOBS.iterator();
        List<Runnable> finished = new ArrayList<>();
        while (iterator.hasNext()) {
            Job job = iterator.next();
            if (job.tick(deadline)) {
                iterator.remove();
                if (job.onDone != null) finished.add(job.onDone);
            }
            if (System.nanoTime() >= deadline) break;
        }
        for (Runnable r : finished) r.run();                // after the loop: what they do may start another hole
    }

    // The jobs hold a level, so forget them when the server stops (otherwise they would survive into the next world)
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        JOBS.clear();
    }

    private static final class Job {
        private final ServerLevel level;
        private final BlockPos center;
        private final double yScale;
        private final Decider decider;
        /** What happens when it's finished (a spacequake may leave a fissure at the bottom), or null. */
        Runnable onDone;

        /** Every position of the hole as (dx, dy, dz) packed into one int, nearest to the middle first. */
        private final int[] offsets;
        private int next = 0;

        /** Blocks on the rim that were changed; they get their neighbour update when the hole is finished. */
        private final List<Long> rim = new ArrayList<>();
        private final double rimStartSq;
        private int rimNext = 0;

        Job(ServerLevel level, BlockPos center, int radius, double yScale, Decider decider) {
            this.level = level;
            this.center = center;
            this.yScale = yScale;
            this.decider = decider;

            double inner = Math.max(0.0D, radius - 1.5D);
            this.rimStartSq = inner * inner;

            // Sort the positions by whole-block distance with a counting sort (cheap, no big sort needed)
            double radiusSq = (double) radius * radius;
            int[] starts = new int[radius + 2];
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        double distSq = dx * dx + yScale * dy * dy + dz * dz;
                        if (distSq <= radiusSq) starts[(int) Math.sqrt(distSq) + 1]++;
                    }
                }
            }
            for (int i = 1; i < starts.length; i++) starts[i] += starts[i - 1];

            this.offsets = new int[starts[starts.length - 1]];
            int[] fill = Arrays.copyOf(starts, starts.length);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        double distSq = dx * dx + yScale * dy * dy + dz * dz;
                        if (distSq <= radiusSq) {
                            offsets[fill[(int) Math.sqrt(distSq)]++] = ((dx + 64) << 14) | ((dy + 64) << 7) | (dz + 64);
                        }
                    }
                }
            }
        }

        /** Works until the deadline. Returns true when the hole is completely finished. */
        boolean tick(long deadline) {
            int steps = 0;

            while (next < offsets.length) {
                if ((++steps & 31) == 0 && System.nanoTime() > deadline) return false;

                int packed = offsets[next++];
                int dx = ((packed >> 14) & 127) - 64;
                int dy = ((packed >> 7) & 127) - 64;
                int dz = (packed & 127) - 64;

                BlockPos pos = center.offset(dx, dy, dz);
                if (!level.isLoaded(pos)) continue;   // never load or generate a chunk for a hole

                BlockState current = level.getBlockState(pos);
                if (current.isAir()) continue;

                double distSq = dx * dx + yScale * dy * dy + dz * dz;
                BlockState wanted = decider.decide(pos, current, distSq, level.random);
                if (wanted == null || wanted == current) continue;

                level.setBlock(pos, wanted, 18);   // 2 = send to players, 16 = no neighbour shape updates
                if (distSq >= rimStartSq) rim.add(pos.asLong());
            }

            // The blocks on the rim tell their neighbours that something changed (falling blocks, water, torches...)
            while (rimNext < rim.size()) {
                if ((++steps & 31) == 0 && System.nanoTime() > deadline) return false;
                level.updateNeighborsAt(BlockPos.of(rim.get(rimNext++)), Blocks.AIR);
            }
            return true;
        }
    }
}
