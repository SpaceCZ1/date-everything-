package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Each player's Spacequake Shelters (lone cores and bunkers' cores), for the per-player limit; saved with the world
 * (data/datealive_bunkers.dat). An entry is "dimension|x|y|z".
 */
public class BunkerData extends SavedData {
    private static final String NAME = "datealive_bunkers";

    private final Map<UUID, Set<String>> cores = new HashMap<>();

    public static BunkerData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(BunkerData::new, BunkerData::load, null), NAME);
    }

    static String key(String dimension, BlockPos pos) {
        return dimension + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
    }

    public int count(UUID player) {
        Set<String> s = cores.get(player);
        return s == null ? 0 : s.size();
    }

    public List<String> of(UUID player) {
        Set<String> s = cores.get(player);
        return s == null ? List.of() : new ArrayList<>(s);
    }

    public void add(UUID player, String dimension, BlockPos pos) {
        if (player == null) return;
        if (cores.computeIfAbsent(player, k -> new LinkedHashSet<>()).add(key(dimension, pos))) setDirty();
    }

    public void remove(UUID player, String dimension, BlockPos pos) {
        if (player == null) return;
        Set<String> s = cores.get(player);
        if (s != null && s.remove(key(dimension, pos))) {
            if (s.isEmpty()) cores.remove(player);
            setDirty();
        }
    }

    public void clear(UUID player) {
        if (cores.remove(player) != null) setDirty();
    }

    public static BunkerData load(CompoundTag tag, HolderLookup.Provider registries) {
        BunkerData data = new BunkerData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            UUID id;
            try {
                id = UUID.fromString(t.getString("player"));
            } catch (IllegalArgumentException broken) {
                continue;
            }
            ListTag c = t.getList("cores", Tag.TAG_STRING);
            Set<String> set = new LinkedHashSet<>();
            for (int j = 0; j < c.size(); j++) set.add(c.getString(j));
            if (!set.isEmpty()) data.cores.put(id, set);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Set<String>> e : cores.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putString("player", e.getKey().toString());
            ListTag c = new ListTag();
            for (String s : e.getValue()) c.add(net.minecraft.nbt.StringTag.valueOf(s));
            t.put("cores", c);
            list.add(t);
        }
        tag.put("players", list);
        return tag;
    }
}
