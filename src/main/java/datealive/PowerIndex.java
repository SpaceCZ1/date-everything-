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
 * Where the loaded geyser vents, perimeter pylons, orbital relays and DEM wrecks' cores are, per dimension (each one's block entity adds itself
 * when its chunk loads and leaves when it unloads or breaks), and which controller each battery port and reactor port belongs
 * to. The Geo Probe, the pylons' links and the relays' channels look here instead of searching blocks. Server side only.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class PowerIndex {
    private PowerIndex() {}

    public static final String GEYSERS = "geysers", PYLONS = "pylons", RELAYS = "relays", WRECKS = "wrecks";

    private static final Map<String, Map<ResourceKey<Level>, Set<BlockPos>>> LOADED = new HashMap<>();
    /** A port (battery or reactor) to its controller, per dimension. */
    private static final Map<ResourceKey<Level>, Map<BlockPos, BlockPos>> PORTS = new HashMap<>();

    public static void add(String what, Level level, BlockPos pos) {
        if (level == null || level.isClientSide()) return;
        LOADED.computeIfAbsent(what, k -> new HashMap<>()).computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(pos.immutable());
    }

    public static void remove(String what, Level level, BlockPos pos) {
        if (level == null || level.isClientSide()) return;
        Map<ResourceKey<Level>, Set<BlockPos>> m = LOADED.get(what);
        Set<BlockPos> set = m == null ? null : m.get(level.dimension());
        if (set != null) set.remove(pos);
    }

    /** All of them in a dimension. */
    public static List<BlockPos> all(String what, ResourceKey<Level> dimension) {
        Map<ResourceKey<Level>, Set<BlockPos>> m = LOADED.get(what);
        Set<BlockPos> set = m == null ? null : m.get(dimension);
        return set == null ? new ArrayList<>() : new ArrayList<>(set);
    }

    /** The dimensions that have any. */
    public static Set<ResourceKey<Level>> dimensions(String what) {
        Map<ResourceKey<Level>, Set<BlockPos>> m = LOADED.get(what);
        return m == null ? Set.of() : new HashSet<>(m.keySet());
    }

    /** Those within {@code radius} blocks of {@code center} (across the ground), nearest first. */
    public static List<BlockPos> near(String what, Level level, BlockPos center, double radius) {
        List<BlockPos> out = new ArrayList<>();
        if (level == null) return out;
        double r2 = radius * radius;
        for (BlockPos p : all(what, level.dimension())) {
            double dx = p.getX() - center.getX(), dz = p.getZ() - center.getZ();
            if (dx * dx + dz * dz <= r2) out.add(p);
        }
        out.sort(Comparator.comparingDouble(p -> p.distSqr(center)));
        return out;
    }

    public static void port(Level level, BlockPos port, BlockPos controller) {
        if (level == null || level.isClientSide()) return;
        PORTS.computeIfAbsent(level.dimension(), k -> new HashMap<>()).put(port.immutable(), controller.immutable());
    }

    /** Forgets every port of a controller. */
    public static void unport(Level level, BlockPos controller) {
        if (level == null || level.isClientSide()) return;
        Map<BlockPos, BlockPos> m = PORTS.get(level.dimension());
        if (m != null) m.values().removeIf(controller::equals);
    }

    /** The controller a port belongs to (null: none). */
    public static BlockPos controllerOf(Level level, BlockPos port) {
        Map<BlockPos, BlockPos> m = level == null ? null : PORTS.get(level.dimension());
        return m == null ? null : m.get(port);
    }

    // a new world (or the next singleplayer save) starts with none
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LOADED.clear();
        PORTS.clear();
    }
}
