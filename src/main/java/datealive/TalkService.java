package datealive;

import com.mojang.logging.LogUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;

/**
 * Runs conversations with spirits on the server.
 *
 * AI talks: she answers what the player types. The AI is asked on a background thread (AiHttp) and its answer is
 * handled back on the server thread. AiTalk keeps the score and the rules.
 * Scripted talks: used when no AI is set up (or it cannot be reached and the config allows the fallback). The client
 * plays them and reports the kinds of answers; ConversationService replays them to work out the result.
 *
 * Both end here, in one place that applies the result and shows it (hearts, sound, a line above the hotbar).
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class TalkService {
    private TalkService() {}

    private static final Logger LOG = LogUtils.getLogger();

    /** The AI talk each player is in. Only touched on the server thread. */
    private static final Map<UUID, AiTalk> TALKS = new HashMap<>();

    /** The player's AI talk, if one is open (Fraxinus reads it). */
    static AiTalk aiTalkOf(ServerPlayer player) {
        return TALKS.get(player.getUUID());
    }

    private static final String NOTES = "ai_notes_";      // + player UUID: what she remembers about that player
    private static final int MAX_NOTES = 8;
    private static final int HOLD_TICKS = 6000;            // she stays put while you talk (5 minutes at most)

    // =================================================================================================================
    // STARTING
    // =================================================================================================================

    public static void start(ServerPlayer player, LivingEntity spirit) {
        long now = player.level().getGameTime();
        CompoundTag data = spirit.getPersistentData();
        endQuietly(player);                                // an older talk that was never closed (first: it may have been the date)
        String blocked = InverseService.talkBlocked(player, spirit);    // a Demon King only listens once she is beaten
        if (blocked != null) {
            refuse(player, spirit, blocked);
            return;
        }
        String busy = DateEventService.busy(player, spirit);            // something is happening on your date first
        if (busy != null) {
            refuse(player, spirit, "Help her first: " + busy.toLowerCase(Locale.ROOT) + ".");
            return;
        }
        boolean rescue = InverseService.rescueReady(player, spirit);    // she is broken: this talk can bring her back
        boolean date = !rescue && DateService.dateTalkReady(player, spirit);   // the date talk ignores the usual wait
        int wait = PayloadChecks.ticksLeft(data.getLong(ConversationService.LAST_TALK), now, DateALiveConfig.talkCooldownTicks());
        if (!date && !rescue && wait > 0) {
            refuse(player, spirit, "She needs a little more time before you can talk again (" + PayloadChecks.waitText(wait) + ").");
            return;
        }

        SpiritPersonas.Persona persona = SpiritPersona.ensure(spirit);
        SpiritPersona.refreshName(spirit);                 // spirits from older worlds get their name tag here
        SpiritChatter.noteActivity(player);                // no comment on the world right after a talk
        int dateBonus = rescue ? 0 : DateService.bonusFor(player, spirit);
        String dateNotice = rescue ? InverseService.notice()
                : date ? DateService.dateNotice(player) + (dateBonus > 0 ? " (+" + dateBonus + " if it goes well)" : "") : "";
        if (rescue) InverseService.talkStarted(player, spirit);
        else DateService.talkStarted(player, spirit);
        AiSettings settings = DateALiveConfig.aiSettings();
        String problem = settings.problem();
        if (problem != null) {
            String notice = dateNotice;
            if (settings.provider() != AiProvider.NONE) {
                LOG.warn("[Date A Live] Using a scripted conversation: {}", problem);
                notice = join("AI not ready: " + problem, dateNotice);
            }
            startScripted(player, spirit, persona, notice, dateBonus);
            return;
        }
        startAi(player, spirit, persona, settings, now, dateNotice, dateBonus);
    }

    private static String join(String a, String b) {
        return a.isEmpty() ? b : b.isEmpty() ? a : a + " " + b;
    }

    private static void startScripted(ServerPlayer player, LivingEntity spirit, SpiritPersonas.Persona persona, String notice, int dateBonus) {
        long now = player.level().getGameTime();
        ConversationService.Started st = ConversationService.start(new TagStore(spirit.getPersistentData()),
                new TagStore(player.getPersistentData()), spirit.getId(), now, ThreadLocalRandom.current().nextLong(), 0);
        if (!st.ok()) {
            refuse(player, spirit, st.refusal());
            return;
        }
        hold(spirit);
        PacketDistributor.sendToPlayer(player, new OpenConversationPayload(spirit.getId(), false, persona.name(),
                SpiritPersonas.personality(persona.personality()).label(), SpiritPersonas.powerLabel(st.identity()), st.identity(),
                st.affection(), st.sealed(), st.favoriteItem(), st.seed(), st.avoidMask(), 0, 0,
                st.lifeGood(), st.lifeNeutral(), st.lifeBad(), persona.twin(), persona.puppet(), notice, dateBonus,
                DateALiveConfig.fraxinusRules().hintsForTalk(), DateALiveConfig.fraxinusRules().wrongChance()));
    }

    private static void startAi(ServerPlayer player, LivingEntity spirit, SpiritPersonas.Persona persona, AiSettings settings, long now,
                                String dateNotice, int dateBonus) {
        CompoundTag data = spirit.getPersistentData();
        String identity = identityOf(spirit);
        int affection = data.getInt(ConversationService.AFFECTION);
        boolean sealed = data.getBoolean(ConversationService.IS_SEALED);
        String stage = SpiritDialogueBank.stageFor(affection, sealed);
        AiTalk talk = new AiTalk(spirit.getId(), identity, persona.name(), stage, affection, now, DateALiveConfig.talkRules());
        talk.setWaiting(true);
        TALKS.put(player.getUUID(), talk);
        hold(spirit);

        PacketDistributor.sendToPlayer(player, new OpenConversationPayload(spirit.getId(), true, persona.name(),
                SpiritPersonas.personality(persona.personality()).label(), SpiritPersonas.powerLabel(identity), identity,
                affection, sealed, data.getString(ConversationService.FAVORITE), 0L, 0L, talk.rules.maxMessages(),
                DateALiveConfig.maxMessageLength(), data.getInt(ConversationService.LIFE_GOOD),
                data.getInt(ConversationService.LIFE_NEUTRAL), data.getInt(ConversationService.LIFE_BAD),
                persona.twin(), persona.puppet(), dateNotice, dateBonus,
                DateALiveConfig.fraxinusRules().hintsForTalk(), DateALiveConfig.fraxinusRules().wrongChance()));

        String system = systemPrompt(player, spirit, persona, talk, talk.rules.maxMessages());
        ask(player, talk, settings, system, talk.openingTurns(), (p, answer) -> {
            LivingEntity sp = spiritFor(p, talk);
            if (sp == null) {
                finishAi(p, null, talk, ChatReplyPayload.END_GONE, "She is gone.", true);
                return;
            }
            if (!answer.ok()) {
                TALKS.remove(p.getUUID());
                release(sp, p);
                if (DateALiveConfig.fallbackToScripted()) {
                    startScripted(p, sp, persona, join("AI unavailable: " + answer.error(), dateNotice), dateBonus);
                } else {
                    DateService.talkFinished(p, sp, false, false);       // nothing was said: the date waits for the next try
                    InverseService.talkFinished(p, sp, 0, 0, false, false);
                    send(p, talk, ChatReplyPayload.END, "She seems lost in thought. (AI unavailable: " + answer.error() + ")",
                            -1, 0, false, ChatReplyPayload.END_ERROR, 0, sp.getPersistentData().getInt(ConversationService.AFFECTION));
                }
                return;
            }
            SpiritReply opening = SpiritReply.parse(answer.text());
            talk.open(opening);
            send(p, talk, ChatReplyPayload.OPENING, opening.reply(), -1, 0, false, ChatReplyPayload.END_NONE, 0, 0);
        });
    }

    // =================================================================================================================
    // A MESSAGE FROM THE PLAYER
    // =================================================================================================================

    public static void message(ServerPlayer player, int targetId, String raw) {
        AiTalk talk = TALKS.get(player.getUUID());
        if (talk == null || talk.targetId != targetId || !talk.canSend()) return;   // not now: ignore quietly
        LivingEntity spirit = spiritFor(player, talk);
        if (spirit == null) {
            finishAi(player, null, talk, ChatReplyPayload.END_GONE, "She is gone.", true);
            return;
        }
        String text = SpiritChatPrompt.cleanPlayerText(raw, DateALiveConfig.maxMessageLength());
        if (text.isEmpty()) return;
        AiSettings settings = DateALiveConfig.aiSettings();
        if (settings.problem() != null) {
            finishAi(player, spirit, talk, ChatReplyPayload.END_ERROR, "The AI is no longer set up (" + settings.problem() + ").", true);
            return;
        }

        talk.setWaiting(true);
        hold(spirit);
        SpiritPersonas.Persona persona = SpiritPersona.ensure(spirit);
        String system = systemPrompt(player, spirit, persona, talk, talk.messagesLeft() - 1);
        ask(player, talk, settings, system, talk.turnsWith(text), (p, answer) -> {
            LivingEntity sp = spiritFor(p, talk);
            if (sp == null) {
                finishAi(p, null, talk, ChatReplyPayload.END_GONE, "She is gone.", true);
                return;
            }
            if (answer.refused()) {                        // the service would not answer what was written: she leaves
                AiTalk.Verdict v = talk.refused(text);
                send(p, talk, ChatReplyPayload.REPLY, SpiritVoices.of("generic").walkout().get(0), v.role(), v.points(), true,
                        ChatReplyPayload.END_NONE, 0, 0);
                finishAi(p, sp, talk, ChatReplyPayload.END_WALKOUT, "", true);
                return;
            }
            if (!answer.ok()) {
                finishAi(p, sp, talk, ChatReplyPayload.END_ERROR, "She didn't answer. (AI error: " + answer.error() + ")", true);
                return;
            }
            SpiritReply reply = SpiritReply.parse(answer.text());
            AiTalk.Verdict v = talk.answer(text, reply);
            if (!reply.remember().isEmpty()) remember(sp, p, reply.remember());
            send(p, talk, ChatReplyPayload.REPLY, reply.reply(), v.role(), v.points(), v.terrible(), ChatReplyPayload.END_NONE, 0, 0);
            if (v.ended()) finishAi(p, sp, talk, v.walkedOut() ? ChatReplyPayload.END_WALKOUT : ChatReplyPayload.END_COMPLETED, "", true);
        });
    }

    // =================================================================================================================
    // FINISHING
    // =================================================================================================================

    /** The conversation window closed: an AI talk ends here; a scripted one is replayed and settled. */
    public static void finish(ServerPlayer player, int targetId, int[] choices) {
        AiTalk talk = TALKS.get(player.getUUID());
        if (talk != null) {
            if (talk.targetId == targetId) finishAi(player, spiritFor(player, talk), talk, ChatReplyPayload.END_LEFT, "", true);
            return;
        }
        Entity target = player.level().getEntity(targetId);
        TagStore playerStore = new TagStore(player.getPersistentData());
        if (!(target instanceof LivingEntity spirit) || !PayloadChecks.canDateNpc(player, target)) {
            ConversationService.abandon(playerStore);
            DateService.talkInterrupted(player);
            return;
        }
        ConversationService.Finished f = ConversationService.finish(new TagStore(spirit.getPersistentData()), playerStore, targetId,
                choices, player.level().getGameTime());
        release(spirit, player);
        if (!f.valid()) {
            LOG.debug("[Date A Live] Ignored a conversation result from {}: {}", player.getName().getString(), f.problem());
            DateService.talkInterrupted(player);
            InverseService.talkFinished(player, spirit, 0, 0, false, false);
            return;
        }
        if (f.cancelled()) {
            DateService.talkFinished(player, spirit, false, false);
            InverseService.talkFinished(player, spirit, 0, 0, false, false);
            return;
        }
        int bonus = DateService.talkFinished(player, spirit, f.walkedOut(), true);
        int delta = f.delta() + bonus;
        int newAffection = f.newAffection() + bonus;
        if (bonus > 0) spirit.getPersistentData().putInt(ConversationService.AFFECTION, newAffection);
        boolean perfect = f.completed() && f.bad() == 0 && f.neutral() == 0;
        show(player, spirit, delta, newAffection, f.walkedOut(), perfect, bonus);
        AffectionDecayHandler.refreshMood(spirit, player);
        InverseService.talkFinished(player, spirit, f.good(), f.bad(), f.walkedOut(), true);   // a rescue talk: did it reach her?
        JournalService.record(player, spirit, null);
    }

    /**
     * Ends an AI talk: applies what it earned (if the player said anything), lets her go and tells the client.
     * spirit may be null when she is gone; then nothing is applied.
     */
    private static void finishAi(ServerPlayer player, LivingEntity spirit, AiTalk talk, int reason, String line, boolean tellClient) {
        TALKS.remove(player.getUUID(), talk);
        talk.close();
        int delta = 0;
        int newAffection = 0;
        if (spirit != null) {
            CompoundTag data = spirit.getPersistentData();
            newAffection = data.getInt(ConversationService.AFFECTION);
            if (talk.messages() > 0) {
                delta = DifficultyService.affection(talk.delta());
                newAffection += delta;
                data.putInt(ConversationService.AFFECTION, newAffection);
                data.putLong(ConversationService.LAST_TALK, player.level().getGameTime());
                data.putInt(ConversationService.LIFE_GOOD, data.getInt(ConversationService.LIFE_GOOD) + talk.good());
                data.putInt(ConversationService.LIFE_NEUTRAL, data.getInt(ConversationService.LIFE_NEUTRAL) + talk.neutral());
                data.putInt(ConversationService.LIFE_BAD, data.getInt(ConversationService.LIFE_BAD) + talk.bad());
                if (talk.walkedOut()) data.putInt(ConversationService.LIFE_WALKOUTS, data.getInt(ConversationService.LIFE_WALKOUTS) + 1);
            }
            int bonus = DateService.talkFinished(player, spirit, talk.walkedOut(), talk.messages() > 0);
            if (bonus > 0) {
                delta += bonus;
                newAffection += bonus;
                data.putInt(ConversationService.AFFECTION, newAffection);
            }
            release(spirit, player);
            if (talk.messages() > 0) {
                boolean perfect = talk.completed() && talk.good() == talk.messages();
                if (tellClient) show(player, spirit, delta, newAffection, talk.walkedOut(), perfect, bonus);
                AffectionDecayHandler.refreshMood(spirit, player);
            }
            InverseService.talkFinished(player, spirit, talk.good(), talk.bad(), talk.walkedOut(), talk.messages() > 0);
            JournalService.record(player, spirit, null);
        } else {
            DateService.talkInterrupted(player);
        }
        if (tellClient) send(player, talk, ChatReplyPayload.END, line, -1, 0, false, reason, delta, newAffection);
    }

    /** Ends a player's AI talk without a window to tell (logging out, server stopping, starting another talk). */
    private static void endQuietly(ServerPlayer player) {
        AiTalk talk = TALKS.get(player.getUUID());
        if (talk == null) return;
        finishAi(player, spiritFor(player, talk), talk, ChatReplyPayload.END_LEFT, "", false);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) endQuietly(player);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) endQuietly(player);
        TALKS.clear();
    }

    /** The player is in a conversation with a spirit (AI or scripted). */
    public static boolean inTalk(ServerPlayer player) {
        return TALKS.containsKey(player.getUUID()) || player.getPersistentData().getBoolean(ConversationService.P_ACTIVE);
    }

    // =================================================================================================================
    // HELPERS
    // =================================================================================================================

    /** Sends a request in the background; "then" runs on the server thread, only if the talk is still the current one. */
    private static void ask(ServerPlayer player, AiTalk talk, AiSettings s, String system, List<AiRequests.ChatTurn> turns,
                            BiConsumer<ServerPlayer, AiRequests.Answer> then) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        UUID id = player.getUUID();
        AiRequests.HttpCall call = AiRequests.build(s, system, turns);
        AiHttp.post(call, s.timeoutSeconds()).thenAccept(result -> server.execute(() -> {
            if (TALKS.get(id) != talk) return;             // the talk ended (or another started) while she was thinking
            talk.setWaiting(false);
            ServerPlayer now = server.getPlayerList().getPlayer(id);
            if (now == null) {
                TALKS.remove(id, talk);
                return;
            }
            AiRequests.Answer answer = result.status() == -1
                    ? new AiRequests.Answer(null, result.error(), false)
                    : AiRequests.read(s.provider(), result.status(), result.body());
            if (!answer.ok()) LOG.warn("[Date A Live] {} ({}) did not answer: {}", s.provider().label(), s.model(), answer.error());
            then.accept(now, answer);
        }));
    }

    private static void send(ServerPlayer player, AiTalk talk, int kind, String text, int role, int points, boolean terrible,
                             int endReason, int delta, int newAffection) {
        PacketDistributor.sendToPlayer(player, new ChatReplyPayload(talk.targetId, kind, text == null ? "" : text, role, points, terrible,
                talk.messagesLeft(), talk.patienceLeft(), talk.good(), talk.neutral(), talk.bad(), endReason, delta, newAffection));
    }

    /** The spirit of this talk, if she still exists and is close enough to talk to; otherwise null. */
    private static LivingEntity spiritFor(ServerPlayer player, AiTalk talk) {
        Entity e = player.level().getEntity(talk.targetId);
        return e instanceof LivingEntity spirit && PayloadChecks.canDateNpc(player, e) ? spirit : null;
    }

    private static String identityOf(LivingEntity spirit) {
        String id = spirit.getPersistentData().getString("spirit_identity");
        return id.isEmpty() ? "sandalphon" : id;
    }

    /** She stops and listens, and does not attack while you talk. */
    private static void hold(LivingEntity spirit) {
        spirit.getPersistentData().putInt("interaction_ticks", HOLD_TICKS);
        if (spirit instanceof Mob mob) mob.setTarget(null);
    }

    /** She may move again; a rogue spirit goes back to attacking. */
    private static void release(LivingEntity spirit, ServerPlayer player) {
        CompoundTag data = spirit.getPersistentData();
        data.putInt("interaction_ticks", 40);
        if (data.getBoolean("is_rogue") && data.getInt(ConversationService.AFFECTION) < 0 && spirit instanceof Mob mob) mob.setTarget(player);
    }

    private static void refuse(ServerPlayer player, LivingEntity spirit, String why) {
        player.displayClientMessage(Component.literal("§c" + why), true);
        player.level().playSound(null, spirit.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    /** Hearts, a sound and a line above the hotbar. */
    private static void show(ServerPlayer player, LivingEntity spirit, int delta, int newAffection, boolean walkedOut, boolean perfect, int dateBonus) {
        ModAdvancements.award(player, "first_talk");
        if (perfect && !walkedOut) ModAdvancements.award(player, "perfect_talk");
        String name = SpiritPersona.name(spirit);
        String change = (delta > 0 ? "+" : "") + delta + (dateBonus > 0 ? ", date bonus +" + dateBonus : "");
        ServerLevel level = player.serverLevel();
        if (walkedOut) {
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, spirit.getX(), spirit.getY() + 2.0, spirit.getZ(), 4, 0.4, 0.3, 0.4, 0);
            level.playSound(null, spirit.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F);
            player.displayClientMessage(Component.literal("§c" + name + " walked away. Affection " + change + " (now " + newAffection + ")"), true);
        } else if (delta > 0) {
            level.sendParticles(ParticleTypes.HEART, spirit.getX(), spirit.getY() + 2.0, spirit.getZ(), perfect ? 8 : 3, 0.5, 0.5, 0.5, 0);
            level.playSound(null, spirit.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, perfect ? 1.4F : 1.0F);
            player.displayClientMessage(Component.literal("§d" + name + (perfect ? " loved that talk! " : " enjoyed that. ")
                    + "Affection " + change + " (now " + newAffection + ")"), true);
        } else {
            player.displayClientMessage(Component.literal("§7" + name + ": affection " + change + " (now " + newAffection + ")"), true);
        }
    }

    private static void remember(LivingEntity spirit, ServerPlayer player, String note) {
        CompoundTag data = spirit.getPersistentData();
        String key = NOTES + player.getUUID();
        ListTag list = data.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) if (list.getString(i).equalsIgnoreCase(note)) return;
        list.add(StringTag.valueOf(note));
        while (list.size() > MAX_NOTES) list.remove(0);
        data.put(key, list);
    }

    private static List<String> notes(LivingEntity spirit, ServerPlayer player) {
        ListTag list = spirit.getPersistentData().getList(NOTES + player.getUUID(), Tag.TAG_STRING);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }

    private static String systemPrompt(ServerPlayer player, LivingEntity spirit, SpiritPersonas.Persona persona, AiTalk talk, int messagesLeft) {
        List<String> notes = notes(spirit, player);
        for (String memory : DateEventService.memories(spirit, player.getUUID())) notes.add("a shared memory: " + memory);
        return SpiritChatPrompt.system(new SpiritChatPrompt.Context(persona.name(), persona.personality(), talk.identity,
                favoriteItemName(spirit), player.getName().getString(), talk.stage, talk.affectionAtStart,
                notes, messagesLeft, WorldSpots.at((ServerLevel) spirit.level(), spirit.blockPosition()).describe(),
                PlayerGender.lines(GenderService.aiLine(player), join(DateService.dateLineForAi(player), InverseService.aiLine(player, spirit)))));   // who she's talking to (docs/43)
    }

    /** Her favourite item as a readable name ("cake"), or "" if she has none. */
    private static String favoriteItemName(LivingEntity spirit) {
        ResourceLocation id = ResourceLocation.tryParse(spirit.getPersistentData().getString(ConversationService.FAVORITE));
        if (id == null) return "";
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) return "";
        return new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT);
    }
}
