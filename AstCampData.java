package datealive;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The AST camps holding captured spirits, saved with the world (data/datealive_ast_camps.dat). */
public class AstCampData extends SavedData {
    private static final String NAME = "datealive_ast_camps";

    /** One camp: who is held there, whose spirit she is, and where (her spot inside the cell). */
    public static final class Camp {
        public final UUID spirit, owner;
        public final String dimension;
        public final int x, y, z;
        public final long since;
        public String name;
        public boolean alerted;

        public Camp(UUID spirit, UUID owner, String dimension, int x, int y, int z, long since, String name) {
            this.spirit = spirit;
            this.owner = owner;
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.since = since;
            this.name = name;
        }
    }

    private final List<Camp> camps = new ArrayList<>();

    public static AstCampData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(AstCampData::new, AstCampData::load, null), NAME);
    }

    public List<Camp> camps() {
        return camps;
    }

    public Camp of(UUID spirit) {
        for (Camp c : camps) if (c.spirit.equals(spirit)) return c;
        return null;
    }

    public void add(Camp camp) {
        camps.removeIf(c -> c.spirit.equals(camp.spirit));
        camps.add(camp);
        setDirty();
    }

    public void remove(UUID spirit) {
        if (camps.removeIf(c -> c.spirit.equals(spirit))) setDirty();
    }

    public static AstCampData load(CompoundTag tag, HolderLookup.Provider registries) {
        AstCampData data = new AstCampData();
        ListTag list = tag.getList("camps", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            try {
                data.camps.add(new Camp(UUID.fromString(t.getString("spirit")), UUID.fromString(t.getString("owner")), t.getString("dim"),
                        t.getInt("x"), t.getInt("y"), t.getInt("z"), t.getLong("since"), t.getString("name")));
            } catch (IllegalArgumentException ignored) {
                // a broken entry: skip it
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Camp c : camps) {
            CompoundTag t = new CompoundTag();
            t.putString("spirit", c.spirit.toString());
            t.putString("owner", c.owner.toString());
            t.putString("dim", c.dimension);
            t.putInt("x", c.x);
            t.putInt("y", c.y);
            t.putInt("z", c.z);
            t.putLong("since", c.since);
            t.putString("name", c.name);
            list.add(t);
        }
        tag.put("camps", list);
        return tag;
    }
}
