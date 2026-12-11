package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Every player's DEM Threat (DemThreat.Meter) and where their Base Core is, saved with the world (data/datealive_dem_threat.dat).
 */
public class DemThreatData extends SavedData {
    private static final String NAME = "datealive_dem_threat";

    /** A Base Core: its world (the dimension's id) and place; {@code offlineUntil} the game time a breached one comes back. */
    public record Base(String dimension, BlockPos pos, long offlineUntil) {
        public boolean online(long now) {
            return now >= offlineUntil;
        }
    }

    private final Map<UUID, DemThreat.Meter> meters = new HashMap<>();
    private final Map<UUID, Base> bases = new HashMap<>();

    public static DemThreatData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(DemThreatData::new, DemThreatData::load, null), NAME);
    }

    public DemThreat.Meter of(UUID player) {
        return meters.computeIfAbsent(player, k -> new DemThreat.Meter());
    }

    public Base base(UUID player) {
        return bases.get(player);
    }

    public void setBase(UUID player, Base base) {
        if (base == null) bases.remove(player);
        else bases.put(player, base);
        setDirty();
    }

    /** The owner of the Base Core at that place, or null. */
    public UUID baseOwner(String dimension, BlockPos pos) {
        for (Map.Entry<UUID, Base> e : bases.entrySet()) {
            if (e.getValue().dimension().equals(dimension) && e.getValue().pos().equals(pos)) return e.getKey();
        }
        return null;
    }

    /** Call after changing a meter, so it gets saved. */
    public void changed() {
        setDirty();
    }

    public static DemThreatData load(CompoundTag tag, HolderLookup.Provider registries) {
        DemThreatData data = new DemThreatData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            UUID id;
            try {
                id = UUID.fromString(t.getString("player"));
            } catch (IllegalArgumentException broken) {
                continue;                                                  // a broken entry: skip it
            }
            data.meters.put(id, new DemThreat.Meter(t.getInt("level"), t.getLong("lastRaise"), t.getLong("lastRaid"), t.getLong("lastScramble")));
            if (t.contains("baseDim")) {
                data.bases.put(id, new Base(t.getString("baseDim"), BlockPos.of(t.getLong("basePos")), t.getLong("baseOffline")));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        java.util.Set<UUID> all = new java.util.LinkedHashSet<>(meters.keySet());
        all.addAll(bases.keySet());
        for (UUID id : all) {
            CompoundTag t = new CompoundTag();
            t.putString("player", id.toString());
            DemThreat.Meter m = meters.get(id);
            if (m != null) {
                t.putInt("level", m.level());
                t.putLong("lastRaise", m.lastRaise());
                t.putLong("lastRaid", m.lastRaid());
                t.putLong("lastScramble", m.lastScramble());
            }
            Base b = bases.get(id);
            if (b != null) {
                t.putString("baseDim", b.dimension());
                t.putLong("basePos", b.pos().asLong());
                t.putLong("baseOffline", b.offlineUntil());
            }
            list.add(t);
        }
        tag.put("players", list);
        return tag;
    }
}
