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
 * Each player's Ratatoskr Beacons on the Moon (docs/36): with one, their shuttles fly to the Moon without a booster and land at
 * it. Saved with the world (data/datealive_moon_beacons.dat). An entry is "dimension|x|y|z".
 */
public class MoonData extends SavedData {
    private static final String NAME = "datealive_moon_beacons";

    private final Map<UUID, Set<String>> beacons = new HashMap<>();

    public static MoonData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(MoonData::new, MoonData::load, null), NAME);
    }

    static String key(String dimension, BlockPos pos) {
        return dimension + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
    }

    public boolean has(UUID player) {
        return player != null && count(player) > 0;
    }

    public int count(UUID player) {
        Set<String> s = beacons.get(player);
        return s == null ? 0 : s.size();
    }

    public List<String> of(UUID player) {
        Set<String> s = beacons.get(player);
        return s == null ? List.of() : new ArrayList<>(s);
    }

    /** Her first beacon's place, or null. */
    public BlockPos first(UUID player) {
        Set<String> s = beacons.get(player);
        if (s == null) return null;
        for (String k : s) {
            BlockPos p = parse(k);
            if (p != null) return p;
        }
        return null;
    }

    /** A place back from its entry (null: not one). */
    static BlockPos parse(String key) {
        String[] p = key == null ? new String[0] : key.split("\\|");
        if (p.length != 4) return null;
        try {
            return new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
        } catch (NumberFormatException broken) {
            return null;
        }
    }

    public void add(UUID player, String dimension, BlockPos pos) {
        if (player == null) return;
        if (beacons.computeIfAbsent(player, k -> new LinkedHashSet<>()).add(key(dimension, pos))) setDirty();
    }

    public void remove(UUID player, String dimension, BlockPos pos) {
        if (player == null) return;
        Set<String> s = beacons.get(player);
        if (s != null && s.remove(key(dimension, pos))) {
            if (s.isEmpty()) beacons.remove(player);
            setDirty();
        }
    }

    public void clear(UUID player) {
        if (beacons.remove(player) != null) setDirty();
    }

    public static MoonData load(CompoundTag tag, HolderLookup.Provider registries) {
        MoonData data = new MoonData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            UUID id;
            try {
                id = UUID.fromString(t.getString("player"));
            } catch (IllegalArgumentException broken) {
                continue;
            }
            ListTag c = t.getList("beacons", Tag.TAG_STRING);
            Set<String> set = new LinkedHashSet<>();
            for (int j = 0; j < c.size(); j++) set.add(c.getString(j));
            if (!set.isEmpty()) data.beacons.put(id, set);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Set<String>> e : beacons.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putString("player", e.getKey().toString());
            ListTag c = new ListTag();
            for (String s : e.getValue()) c.add(net.minecraft.nbt.StringTag.valueOf(s));
            t.put("beacons", c);
            list.add(t);
        }
        tag.put("players", list);
        return tag;
    }
}
