package datealive;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Keeps the Spirit Journal up to date: whenever you meet, talk to, gift, seal, date or summon a spirit, her entry is
 * refreshed from what she is now. When she wanders out of loaded areas, her last position is kept, so a sealed spirit
 * can still be summoned from far away.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class JournalService {
    private JournalService() {}

    /** Refreshes her entry in this player's journal (creating it the first time), then applies change (may be null). */
    public static void record(ServerPlayer player, LivingEntity spirit, Consumer<JournalEntry> change) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        SpiritJournal journal = SpiritJournal.get(server);
        long now = server.overworld().getGameTime();
        JournalEntry e = journal.entry(player.getUUID(), spirit.getUUID(), now);
        refresh(e, spirit, player.getUUID(), now);
        if (change != null) change.accept(e);
        journal.setDirty();
    }

    /** Copies what she is now into the entry. */
    static void refresh(JournalEntry e, LivingEntity spirit, UUID player, long now) {
        SpiritPersonas.Persona persona = SpiritPersona.ensure(spirit);
        CompoundTag d = spirit.getPersistentData();
        e.name = persona.name();
        e.personality = persona.personality();
        e.identity = d.getString("spirit_identity").isEmpty() ? "sandalphon" : d.getString("spirit_identity");
        boolean held = d.getBoolean(AstCampService.HELD);
        e.status = !spirit.isAlive() ? "gone" : held ? "captured" : d.getBoolean("is_inverse") ? "demon king" : d.getBoolean("is_sealed") ? "sealed"
                : d.getBoolean("is_rogue") ? "rogue" : "wild";
        e.sealedByYou = d.getBoolean("is_sealed") && player.toString().equals(d.getString("sealed_by"));
        String camp = held && spirit.getServer() != null ? AstCampService.where(spirit.getServer(), spirit.getUUID()) : null;
        e.heldAt = camp == null ? "" : camp;
        if (e.sealedByYou) {
            d.putString(SpiritHome.JOBS_OFF, String.join(",", e.jobsOff));      // your choices in the journal win
            e.jobLines.clear();
            e.jobLines.addAll(SpiritHome.jobLines(spirit));
            e.home = SpiritHome.homeText(spirit);
            e.canSendHome = spirit.isAlive() && !held && SpiritHome.hasHome(spirit) && !SpiritHome.atHome(spirit);
        } else {
            e.jobLines.clear();
            e.home = "";
            e.canSendHome = false;
        }
        e.affection = d.getInt(ConversationService.AFFECTION);
        e.dimension = spirit.level().dimension().location().toString();
        e.x = spirit.getX();
        e.y = spirit.getY();
        e.z = spirit.getZ();
        e.lastSeen = now;
        e.good = d.getInt(ConversationService.LIFE_GOOD);
        e.neutral = d.getInt(ConversationService.LIFE_NEUTRAL);
        e.bad = d.getInt(ConversationService.LIFE_BAD);
        e.walkouts = d.getInt(ConversationService.LIFE_WALKOUTS);
        ListTag notes = d.getList("ai_notes_" + player, Tag.TAG_STRING);
        e.notes.clear();
        for (int i = 0; i < notes.size() && i < JournalEntry.MAX_NOTES; i++) e.notes.add(notes.getString(i));
        e.memories.clear();
        e.memories.addAll(DateEventService.memories(spirit, player));
    }

    /** A spirit with this id, if she is loaded in any dimension (and alive), else null. */
    public static LivingEntity findLoaded(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(id);
            if (e instanceof LivingEntity l && l.isAlive()) return l;
        }
        return null;
    }

    /** The player pressed the journal key: refresh what can be seen, then send the journal. */
    public static void open(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        SpiritJournal journal = SpiritJournal.get(server);
        long now = server.overworld().getGameTime();
        for (JournalEntry e : journal.entries(player.getUUID())) {
            if (e.status.equals("gone")) continue;
            LivingEntity spirit = findLoaded(server, e.spirit);
            if (spirit != null) {
                refresh(e, spirit, player.getUUID(), now);
                continue;
            }
            e.canSendHome = false;                                      // "Send home" needs her nearby
            if (e.status.equals("captured") && !AstCampService.held(e.spirit)) {   // someone broke her out while you were away
                e.status = e.sealedByYou ? "sealed" : "wild";
                e.heldAt = "";
            }
        }
        journal.setDirty();
        PacketDistributor.sendToPlayer(player, new JournalDataPayload(views(player, journal, now), alertText(player)));
    }

    static List<JournalEntry.View> views(ServerPlayer player, SpiritJournal journal, long now) {
        List<JournalEntry> list = new ArrayList<>(journal.entries(player.getUUID()));
        list.sort(Comparator.<JournalEntry>comparingInt(e -> e.sealedByYou && e.status.equals("sealed") ? 0 : e.status.equals("gone") ? 2 : 1)
                .thenComparing(Comparator.comparingLong((JournalEntry e) -> e.lastSeen).reversed()));
        List<JournalEntry.View> views = new ArrayList<>();
        int cooldown = DateALiveConfig.summonCooldownTicks();
        for (JournalEntry e : list) {
            if (views.size() >= JournalDataPayload.MAX_ENTRIES) break;
            views.add(e.view(now, cooldown, DateService.journalInfo(player, e.spirit)));
        }
        return views;
    }

    // =================================================================================================================
    // EVENTS
    // =================================================================================================================

    /** She left the loaded world (or was moved): keep where she was. */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity spirit)
                || !spirit.getPersistentData().getBoolean("is_spirit_ritual")) return;
        MinecraftServer server = spirit.getServer();
        if (server == null) return;
        SpiritJournal journal = SpiritJournal.get(server);
        List<JournalEntry> entries = journal.entriesAbout(spirit.getUUID());
        if (entries.isEmpty()) return;
        for (JournalEntry e : entries) {
            if (e.status.equals("gone")) continue;
            e.dimension = spirit.level().dimension().location().toString();
            e.x = spirit.getX();
            e.y = spirit.getY();
            e.z = spirit.getZ();
        }
        journal.setDirty();
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity spirit = event.getEntity();
        if (spirit.level().isClientSide() || !spirit.getPersistentData().getBoolean("is_spirit_ritual")) return;
        MinecraftServer server = spirit.getServer();
        if (server == null) return;
        SpiritJournal journal = SpiritJournal.get(server);
        for (JournalEntry e : journal.entriesAbout(spirit.getUUID())) {
            e.status = "gone";
            e.sealedByYou = false;
        }
        journal.setDirty();
    }

    /** "AST alert 45% (watched)" for the journal's header. */
    static String alertText(ServerPlayer player) {
        int level = AstRaidService.alertOf(player);
        String dem = DemRaidService.journalText(player);
        return "AST alert " + level + "% (" + AstAlert.label(level, DateALiveConfig.astRules()) + ")" + (dem.isEmpty() ? "" : " · " + dem);
    }
}
