package datealive;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Things a spirit says out loud in a speech bubble: reacting to a gift, commenting on the world while she follows you,
 * and her lines during dates and summons. The AI writes them when it is set up (and aiForReactions is on); otherwise,
 * or when it fails, a scripted line from SpiritLines is used.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class SpiritChatter {
    private SpiritChatter() {}

    private static final Logger LOG = LogUtils.getLogger();
    private static final Map<UUID, CommentTracker> TRACKERS = new HashMap<>();
    private static final Set<UUID> WAITING = new HashSet<>();      // players whose companion's comment is being written

    /** The server stopped (in single player: you left the world): its chatter is forgotten (docs/38). */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        TRACKERS.clear();
        WAITING.clear();
    }
    private static final double COMPANION_RANGE = 16.0;

    // =================================================================================================================
    // SPEAKING
    // =================================================================================================================

    /** She reacts to a gift. tier: 0 hated, 1 unimpressed, 2 liked, 3 her favourite. */
    public static void giftReaction(ServerPlayer player, LivingEntity spirit, String item, int tier) {
        int t = Math.max(0, Math.min(3, tier));
        String fallback = SpiritLines.fill(SpiritLines.pick(SpiritLines.GIFT.get(t), SpiritChatter::random),
                player.getName().getString(), item.toLowerCase(java.util.Locale.ROOT), "");
        speak(player, spirit, ChatterPrompts.gift(player.getName().getString(), item, t), fallback, null);
    }

    /**
     * She says one line: written by the AI when possible (with "..." over her head meanwhile), otherwise the fallback.
     * done runs afterwards on the server thread (may be null).
     */
    public static void speak(ServerPlayer player, LivingEntity spirit, String direction, String fallback, Runnable done) {
        MinecraftServer server = player.getServer();
        AiSettings settings = DateALiveConfig.aiSettings();
        if (server == null || !DateALiveConfig.aiForReactions() || settings.problem() != null) {
            SpeechBubbles.say(spirit, fallback);
            if (done != null) done.run();
            return;
        }
        SpeechBubbles.thinking(spirit);
        ServerLevel level = (ServerLevel) spirit.level();
        int id = spirit.getId();
        String system = ChatterPrompts.system(who(player, spirit));
        AiRequests.HttpCall call = AiRequests.build(settings, system, List.of(new AiRequests.ChatTurn(true, direction)));
        AiHttp.post(call, settings.timeoutSeconds()).thenAccept(result -> server.execute(() -> {
            AiRequests.Answer answer = result.status() == -1
                    ? new AiRequests.Answer(null, result.error(), false)
                    : AiRequests.read(settings.provider(), result.status(), result.body());
            String line = fallback;
            if (answer.ok()) {
                String said = SpiritReply.parse(answer.text()).reply();
                if (!said.equals("...")) line = said;
            } else {
                LOG.warn("[Date A Live] {} could not write a reaction: {}", settings.provider().label(), answer.error());
            }
            Entity e = level.getEntity(id);
            if (e instanceof LivingEntity l && l.isAlive()) SpeechBubbles.say(l, line);
            if (done != null) done.run();
        }));
    }

    private static ChatterPrompts.Who who(ServerPlayer player, LivingEntity spirit) {
        SpiritPersonas.Persona persona = SpiritPersona.ensure(spirit);
        CompoundTag data = spirit.getPersistentData();
        String identity = data.getString("spirit_identity");
        String stage = SpiritDialogueBank.stageFor(data.getInt(ConversationService.AFFECTION), data.getBoolean(ConversationService.IS_SEALED));
        String place = WorldSpots.at((ServerLevel) spirit.level(), spirit.blockPosition()).describe();
        return new ChatterPrompts.Who(persona.name(), persona.personality(), identity.isEmpty() ? "sandalphon" : identity,
                player.getName().getString(), stage, PlayerGender.lines(GenderService.aiLine(player), place));   // who she's talking to (docs/43)
    }

    static int random(int bound) {
        return ThreadLocalRandom.current().nextInt(bound);
    }

    // =================================================================================================================
    // COMMENTS ON THE WORLD
    // =================================================================================================================

    /** The player just talked with a spirit: no comment right after that. */
    public static void noteActivity(ServerPlayer player) {
        TRACKERS.computeIfAbsent(player.getUUID(), k -> new CommentTracker()).spoke(player.level().getGameTime());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!DateALiveConfig.commentsEnabled()) return;
        UUID id = player.getUUID();
        CommentTracker tracker = TRACKERS.computeIfAbsent(id, k -> new CommentTracker());
        long now = player.level().getGameTime();
        WorldSpot spot = WorldSpots.at(player.serverLevel(), player.blockPosition());
        CommentTracker.Moment moment = tracker.observe(now, spot, player.getHealth() / Math.max(1.0F, player.getMaxHealth()));
        if (moment == null && tracker.quiet(now, DateALiveConfig.quietTicks())) moment = CommentTracker.Moment.QUIET;
        if (moment == null || WAITING.contains(id) || TalkService.inTalk(player)) return;
        if (!tracker.ready(now, DateALiveConfig.commentCooldownTicks())) return;

        LivingEntity spirit = companion(player);
        if (spirit == null) return;
        tracker.spoke(now);
        String detail = moment == CommentTracker.Moment.BIG_KILL ? tracker.queuedDetail() : "";
        String fallback = SpiritLines.fill(SpiritLines.pick(SpiritLines.COMMENTS.get(moment), SpiritChatter::random),
                player.getName().getString(), "", "");
        WAITING.add(id);
        speak(player, spirit, ChatterPrompts.moment(moment, detail), fallback, () -> WAITING.remove(id));
    }

    /** A spirit walking with the player: sealed to them, or their date. The nearest one that can speak. */
    static LivingEntity companion(ServerPlayer player) {
        String me = player.getUUID().toString();
        UUID date = DateService.partnerSpirit(player);
        List<LivingEntity> near = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(COMPANION_RANGE), e -> {
            if (e == player || !e.isAlive()) return false;
            CompoundTag d = e.getPersistentData();
            return (d.getBoolean(ConversationService.IS_SEALED) && me.equals(d.getString("sealed_by"))) || e.getUUID().equals(date);
        });
        LivingEntity best = null;
        for (LivingEntity e : near) if (best == null || e.distanceToSqr(player) < best.distanceToSqr(player)) best = e;
        return best;
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide() || !(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        if (dead instanceof Enemy && dead.getMaxHealth() >= 40.0F && !dead.getPersistentData().getBoolean("is_spirit_ritual")) {
            TRACKERS.computeIfAbsent(killer.getUUID(), k -> new CommentTracker())
                    .queue(CommentTracker.Moment.BIG_KILL, dead.getName().getString());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACKERS.remove(event.getEntity().getUUID());
        WAITING.remove(event.getEntity().getUUID());
    }
}
