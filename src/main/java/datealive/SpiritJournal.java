package datealive;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Spirit Journal of every player: one JournalEntry per spirit they have met. Saved with the world
 * (data/datealive_journal.dat), so it also knows about spirits far away in unloaded areas.
 */
public class SpiritJournal extends SavedData {
    private static final String DATA_NAME = "datealive_journal";

    private final Map<UUID, Map<UUID, JournalEntry>> byPlayer = new HashMap<>();

    public static SpiritJournal get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(SpiritJournal::new, SpiritJournal::load, null), DATA_NAME);
    }

    /** The entry for this spirit in this player's journal, created (met now) if there is none yet. */
    public JournalEntry entry(UUID player, UUID spirit, long now) {
        JournalEntry e = byPlayer.computeIfAbsent(player, k -> new HashMap<>()).get(spirit);
        if (e == null) {
            e = new JournalEntry(spirit);
            e.firstMet = now;
            byPlayer.get(player).put(spirit, e);
            setDirty();
        }
        return e;
    }

    /** The entry, or null if the player never met her. */
    public JournalEntry find(UUID player, UUID spirit) {
        Map<UUID, JournalEntry> m = byPlayer.get(player);
        return m == null ? null : m.get(spirit);
    }

    public Collection<JournalEntry> entries(UUID player) {
        Map<UUID, JournalEntry> m = byPlayer.get(player);
        return m == null ? List.of() : m.values();
    }

    /** Every player's entry about this spirit. */
    public List<JournalEntry> entriesAbout(UUID spirit) {
        List<JournalEntry> out = new ArrayList<>();
        for (Map<UUID, JournalEntry> m : byPlayer.values()) {
            JournalEntry e = m.get(spirit);
            if (e != null) out.add(e);
        }
        return out;
    }

    // =================================================================================================================
    // SAVING
    // =================================================================================================================

    public static SpiritJournal load(CompoundTag tag, HolderLookup.Provider registries) {
        SpiritJournal journal = new SpiritJournal();
        ListTag players = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < players.size(); i++) {
            CompoundTag p = players.getCompound(i);
            UUID player;
            try {
                player = UUID.fromString(p.getString("player"));
            } catch (IllegalArgumentException bad) {
                continue;
            }
            Map<UUID, JournalEntry> entries = journal.byPlayer.computeIfAbsent(player, k -> new HashMap<>());
            ListTag list = p.getList("entries", Tag.TAG_COMPOUND);
            for (int j = 0; j < list.size(); j++) {
                JournalEntry e = read(list.getCompound(j));
                if (e != null) entries.put(e.spirit, e);
            }
        }
        return journal;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag players = new ListTag();
        for (Map.Entry<UUID, Map<UUID, JournalEntry>> p : byPlayer.entrySet()) {
            CompoundTag pt = new CompoundTag();
            pt.putString("player", p.getKey().toString());
            ListTag list = new ListTag();
            for (JournalEntry e : p.getValue().values()) list.add(write(e));
            pt.put("entries", list);
            players.add(pt);
        }
        tag.put("players", players);
        return tag;
    }

    static CompoundTag write(JournalEntry e) {
        CompoundTag t = new CompoundTag();
        t.putString("spirit", e.spirit.toString());
        t.putString("name", e.name);
        t.putString("personality", e.personality);
        t.putString("identity", e.identity);
        t.putString("status", e.status);
        t.putString("dimension", e.dimension);
        t.putString("lovedGift", e.lovedGift);
        t.putString("lastDatePlace", e.lastDatePlace);
        t.putInt("affection", e.affection);
        t.putInt("good", e.good);
        t.putInt("neutral", e.neutral);
        t.putInt("bad", e.bad);
        t.putInt("walkouts", e.walkouts);
        t.putInt("gifts", e.gifts);
        t.putInt("dates", e.dates);
        t.putBoolean("sealedByYou", e.sealedByYou);
        t.putDouble("x", e.x);
        t.putDouble("y", e.y);
        t.putDouble("z", e.z);
        t.putLong("firstMet", e.firstMet);
        t.putLong("lastSeen", e.lastSeen);
        t.putLong("lastSummon", e.lastSummon);
        ListTag notes = new ListTag();
        for (String n : e.notes) notes.add(StringTag.valueOf(n));
        t.put("notes", notes);
        ListTag memories = new ListTag();
        for (String m : e.memories) memories.add(StringTag.valueOf(m));
        t.put("memories", memories);
        t.putString("home", e.home);
        t.putString("heldAt", e.heldAt);
        ListTag jobs = new ListTag();
        for (String j : e.jobLines) jobs.add(StringTag.valueOf(j));
        t.put("jobLines", jobs);
        t.putString("jobsOff", String.join(",", e.jobsOff));
        return t;
    }

    static JournalEntry read(CompoundTag t) {
        JournalEntry e;
        try {
            e = new JournalEntry(UUID.fromString(t.getString("spirit")));
        } catch (IllegalArgumentException bad) {
            return null;
        }
        e.name = t.getString("name");
        e.personality = t.getString("personality");
        e.identity = t.getString("identity");
        e.status = t.getString("status").isEmpty() ? "wild" : t.getString("status");
        e.dimension = t.getString("dimension").isEmpty() ? "minecraft:overworld" : t.getString("dimension");
        e.lovedGift = t.getString("lovedGift");
        e.lastDatePlace = t.getString("lastDatePlace");
        e.affection = t.getInt("affection");
        e.good = t.getInt("good");
        e.neutral = t.getInt("neutral");
        e.bad = t.getInt("bad");
        e.walkouts = t.getInt("walkouts");
        e.gifts = t.getInt("gifts");
        e.dates = t.getInt("dates");
        e.sealedByYou = t.getBoolean("sealedByYou");
        e.x = t.getDouble("x");
        e.y = t.getDouble("y");
        e.z = t.getDouble("z");
        e.firstMet = t.getLong("firstMet");
        e.lastSeen = t.getLong("lastSeen");
        e.lastSummon = t.getLong("lastSummon");
        ListTag notes = t.getList("notes", Tag.TAG_STRING);
        for (int i = 0; i < notes.size() && i < JournalEntry.MAX_NOTES; i++) e.notes.add(notes.getString(i));
        ListTag memories = t.getList("memories", Tag.TAG_STRING);
        for (int i = 0; i < memories.size() && i < JournalEntry.MAX_MEMORIES; i++) e.memories.add(memories.getString(i));
        e.home = t.getString("home");
        e.heldAt = t.getString("heldAt");
        ListTag jobs = t.getList("jobLines", Tag.TAG_STRING);
        for (int i = 0; i < jobs.size() && i < SpiritJobs.JOBS_PER_SPIRIT; i++) e.jobLines.add(jobs.getString(i));
        for (SpiritJobs.Job j : SpiritJobs.parseSet(t.getString("jobsOff"))) e.jobsOff.add(j.name());
        return e;
    }
}
