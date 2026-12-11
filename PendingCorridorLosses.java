package datealive;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Corridors that were lost while their owner (Shido) was offline.
 *
 * FIX: when a sealed spirit died or went rogue while her owner was not online, nothing could remove her from his
 * list, so he kept her power forever. The loss is written down here (it is saved with the world) and applied the
 * next time he logs in.
 */
public class PendingCorridorLosses extends SavedData {
    private static final String DATA_NAME = "datealive_pending_corridor_losses";

    private final Map<UUID, List<String>> losses = new HashMap<>();

    public static PendingCorridorLosses get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(PendingCorridorLosses::new, PendingCorridorLosses::load, null), DATA_NAME);
    }

    public static PendingCorridorLosses load(CompoundTag tag, HolderLookup.Provider registries) {
        PendingCorridorLosses data = new PendingCorridorLosses();
        ListTag list = tag.getList("losses", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            try {
                data.losses.computeIfAbsent(UUID.fromString(entry.getString("owner")), k -> new ArrayList<>()).add(entry.getString("identity"));
            } catch (IllegalArgumentException ignored) {
                // damaged entry, skip it
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, List<String>> entry : losses.entrySet()) {
            for (String identity : entry.getValue()) {
                CompoundTag item = new CompoundTag();
                item.putString("owner", entry.getKey().toString());
                item.putString("identity", identity);
                list.add(item);
            }
        }
        tag.put("losses", list);
        return tag;
    }

    public void add(UUID owner, String identity) {
        losses.computeIfAbsent(owner, k -> new ArrayList<>()).add(identity);
        setDirty();
    }

    /** Returns everything this player lost while away, and forgets it. */
    public List<String> take(UUID owner) {
        List<String> result = losses.remove(owner);
        if (result == null) return List.of();
        setDirty();
        return result;
    }
}
