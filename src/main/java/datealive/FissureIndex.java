package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Where the loaded fissures are, per dimension (each fissure's block entity adds itself when its chunk loads and leaves when it
 * unloads or breaks). The Crystal Radar and a Wizard's Reiryoku Scanner look here instead of searching blocks. Server side only.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class FissureIndex {
    private FissureIndex() {}

    private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new HashMap<>();

    public static void add(Level level, BlockPos pos) {
        if (level == null || level.isClientSide()) return;
        LOADED.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(pos.immutable());
    }

    public static void remove(Level level, BlockPos pos) {
        if (level == null || level.isClientSide()) return;
        Set<BlockPos> set = LOADED.get(level.dimension());
        if (set != null) set.remove(pos);
    }

    /** The loaded fissures within {@code radius} blocks of {@code center}, nearest first. */
    public static List<BlockPos> near(Level level, BlockPos center, double radius) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> set = level == null ? null : LOADED.get(level.dimension());
        if (set == null) return out;
        double r2 = radius * radius;
        for (BlockPos p : set) if (p.distSqr(center) <= r2) out.add(p);
        out.sort(Comparator.comparingDouble(p -> p.distSqr(center)));
        return out;
    }

    public static int size(Level level) {
        Set<BlockPos> set = level == null ? null : LOADED.get(level.dimension());
        return set == null ? 0 : set.size();
    }

    // a new world (or the next singleplayer save) starts with none
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LOADED.clear();
    }
}
