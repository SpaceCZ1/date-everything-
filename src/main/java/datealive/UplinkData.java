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
 * Each player's Uplink Arrays in orbit (docs/35): a dish on Earth works while its owner has one. Saved with the world
 * (data/datealive_uplinks.dat). An entry is "dimension|x|y|z".
 */
public class UplinkData extends SavedData {
    private static final String NAME = "datealive_uplinks";

    private final Map<UUID, Set<String>> arrays = new HashMap<>();

    public static UplinkData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(UplinkData::new, UplinkData::load, null), NAME);
    }

    static String key(String dimension, BlockPos pos) {
        return dimension + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
    }

    public boolean has(UUID player) {
        return player != null && count(player) > 0;
    }

    public int count(UUID player) {
        Set<String> s = arrays.get(player);
        return s == null ? 0 : s.size();
    }

    public List<String> of(UUID player) {
        Set<String> s = arrays.get(player);
        return s == null ? List.of() : new ArrayList<>(s);
    }

    public void add(UUID player, String dimension, BlockPos pos) {
        if (player == null) return;
        if (arrays.computeIfAbsent(player, k -> new LinkedHashSet<>()).add(key(dimension, pos))) setDirty();
    }

    public void remove(UUID player, String dimension, BlockPos pos) {
        if (player == null) return;
        Set<String> s = arrays.get(player);
        if (s != null && s.remove(key(dimension, pos))) {
            if (s.isEmpty()) arrays.remove(player);
            setDirty();
        }
    }

    public void clear(UUID player) {
        if (arrays.remove(player) != null) setDirty();
    }

    public static UplinkData load(CompoundTag tag, HolderLookup.Provider registries) {
        UplinkData data = new UplinkData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            UUID id;
            try {
                id = UUID.fromString(t.getString("player"));
            } catch (IllegalArgumentException broken) {
                continue;
            }
            ListTag c = t.getList("arrays", Tag.TAG_STRING);
            Set<String> set = new LinkedHashSet<>();
            for (int j = 0; j < c.size(); j++) set.add(c.getString(j));
            if (!set.isEmpty()) data.arrays.put(id, set);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Set<String>> e : arrays.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putString("player", e.getKey().toString());
            ListTag c = new ListTag();
            for (String s : e.getValue()) c.add(net.minecraft.nbt.StringTag.valueOf(s));
            t.put("arrays", c);
            list.add(t);
        }
        tag.put("players", list);
        return tag;
    }
}
