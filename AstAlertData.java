package datealive;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Every player's AST alert, saved with the world (data/datealive_ast_alert.dat). */
public class AstAlertData extends SavedData {
    private static final String NAME = "datealive_ast_alert";
    private final Map<UUID, AstAlert> byPlayer = new HashMap<>();

    public static AstAlertData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(AstAlertData::new, AstAlertData::load, null), NAME);
    }

    public AstAlert of(UUID player) {
        return byPlayer.computeIfAbsent(player, k -> new AstAlert());
    }

    /** Call after changing an alert, so it gets saved. */
    public void changed() {
        setDirty();
    }

    public static AstAlertData load(CompoundTag tag, HolderLookup.Provider registries) {
        AstAlertData data = new AstAlertData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            try {
                data.byPlayer.put(UUID.fromString(t.getString("player")), new AstAlert(t.getInt("level"), t.getLong("lastRaid")));
            } catch (IllegalArgumentException ignored) {
                // a broken entry: skip it
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, AstAlert> e : byPlayer.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putString("player", e.getKey().toString());
            t.putInt("level", e.getValue().level());
            t.putLong("lastRaid", e.getValue().lastRaid());
            list.add(t);
        }
        tag.put("players", list);
        return tag;
    }
}
