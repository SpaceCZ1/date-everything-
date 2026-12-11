package datealive;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Who has beaten Isaac Westcott (docs/37): each player once. Saved with the world (data/datealive_westcott.dat).
 */
public class WestcottData extends SavedData {
    private static final String NAME = "datealive_westcott";

    private final Set<UUID> beaten = new LinkedHashSet<>();

    public static WestcottData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(WestcottData::new, WestcottData::load, null), NAME);
    }

    public boolean beaten(UUID player) {
        return player != null && beaten.contains(player);
    }

    public Set<UUID> all() {
        return new LinkedHashSet<>(beaten);
    }

    public void win(UUID player) {
        if (player != null && beaten.add(player)) setDirty();
    }

    public boolean forget(UUID player) {
        boolean was = beaten.remove(player);
        if (was) setDirty();
        return was;
    }

    public static WestcottData load(CompoundTag tag, HolderLookup.Provider registries) {
        WestcottData data = new WestcottData();
        ListTag list = tag.getList("beaten", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            try {
                data.beaten.add(UUID.fromString(list.getString(i)));
            } catch (IllegalArgumentException broken) {
                // a broken entry: skipped
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (UUID id : beaten) list.add(StringTag.valueOf(id.toString()));
        tag.put("beaten", list);
        return tag;
    }
}
