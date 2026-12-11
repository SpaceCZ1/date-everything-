package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Spirit routes, the Minecraft side (docs/45; the rules are Route's, the stories Routes'). From the dating menu's "Her Story"
 * button: a chapter begins, and its steps run one after another. A scene goes to the player's screen (in her own voice with an
 * AI set up); an outing has her follow you (DateFollowGoal) until you're both there; a gift is the item in your hand when you
 * right-click her. Her place in her story is kept on her, with the player she's living it with. Sealing waits for its good
 * ending.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class RouteService {
    private RouteService() {}

    private static final Logger LOG = LoggerFactory.getLogger("datealive");
    public static final String STATE = "route_state";
    static final double NEAR = 8.0;
    static final int LEAVE_TICKS = 100;

    /** Outings under way: her UUID to the player's. */
    static final Map<UUID, UUID> OUTINGS = new HashMap<>();
    /** Spirits leaving for good (the "she leaves" ending): her UUID to the game time she goes. */
    static final Map<UUID, Long> LEAVING = new HashMap<>();
    /** Players waiting for her lines from the AI (so a second press doesn't ask twice). */
    static final Set<UUID> WAITING = new HashSet<>();

    // =================================================================================================================
    // HER STORY ON HER
    // =================================================================================================================

    public static Route.Story story(LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        if (!d.getBoolean("is_spirit_ritual") && !(spirit instanceof SpiritEntity)) return null;
        // a Demon King is still in her Angel's story (a canon inverse goes by another name until she's brought back)
        String angel = d.getBoolean("is_inverse") ? InverseService.purifiedIdentity(d) : null;
        return Routes.of(angel != null ? angel : d.getString("spirit_identity"));
    }

    public static Route.State state(LivingEntity spirit) {
        return Route.State.parse(spirit.getPersistentData().getString(STATE));
    }

    static void save(LivingEntity spirit, Route.State s) {
        spirit.getPersistentData().putString(STATE, s.format());
    }

    static Route.Names names(ServerPlayer p, LivingEntity spirit) {
        SpiritPersonas.Persona persona = SpiritPersona.ensure(spirit);
        String identity = spirit.getPersistentData().getString("spirit_identity");
        return new Route.Names(persona.name(), p.getName().getString(), persona.puppet(), SpiritPersonas.powerLabel(identity), persona.twin());
    }

    /** Why she can't take part now (null: she can). */
    static String blocked(LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        if (d.getBoolean("is_inverse")) return "She's a Demon King: bring her back first";
        if (d.getBoolean("is_rogue")) return "She's gone rogue";
        if (d.getBoolean(ConversationService.IS_SEALED)) return "Already sealed";
        return null;
    }

    /** What the dating menu shows about her story for this player. */
    public static Route.Menu menu(ServerPlayer p, LivingEntity spirit) {
        Route.Story story = story(spirit);
        if (story == null) return new Route.Menu(Route.Avail.NONE, "");
        Route.State s = state(spirit);
        Route.Menu m = Route.menu(story, s, DateALiveConfig.routeRules(), p.getUUID().toString(), spirit.getPersistentData().getInt(ConversationService.AFFECTION),
                p.serverLevel().getGameTime(), blocked(spirit));
        if (m.avail() == Route.Avail.ACTIVE && WAITING.contains(p.getUUID())) return new Route.Menu(Route.Avail.WAIT, "She's gathering her thoughts...");
        return m;
    }

    /** For DatingAndSealingSystem.sealingProblem: why her story won't let her be sealed yet (null: it will). */
    public static String sealProblem(LivingEntity spirit) {
        Route.Rules r = DateALiveConfig.routeRules();
        if (spirit.getPersistentData().getBoolean("is_inverse")) {
            // a Demon King is purified by sealing, unless her own story broke her: then she's brought back (not sealed), and its
            // last chapter waits to be lived again (purified, below)
            return r.enabled() && r.gateSealing() && state(spirit).ending() == Route.Ending.INVERTED ? BROKEN : null;
        }
        return Route.sealProblem(story(spirit), state(spirit), r);
    }

    static final String BROKEN = "§cHer story broke her heart: bring her back, then finish it.";

    /** For DateFollowGoal: the player she's on an outing with (null: none). */
    public static UUID outingPartner(LivingEntity spirit) {
        return OUTINGS.get(spirit.getUUID());
    }

    /** She was brought back from being a Demon King: if her story ended in that, its last chapter can be lived again. */
    public static void purified(LivingEntity spirit) {
        Route.State s = state(spirit);
        if (s.ending() != Route.Ending.INVERTED) return;
        Route.Story story = story(spirit);
        if (story == null) return;
        save(spirit, Route.replay(story, s));
    }

    // =================================================================================================================
    // THE BUTTON, AND EACH STEP
    // =================================================================================================================

    static LivingEntity find(ServerPlayer p, int entityId) {
        Entity e = p.serverLevel().getEntity(entityId);
        return e instanceof LivingEntity l && l.isAlive() && l.distanceToSqr(p) <= 64 * 64 ? l : null;
    }

    /** The dating menu's "Her Story": begin her next chapter (or her last again), or carry on where you are. */
    public static void press(ServerPlayer p, int entityId) {
        LivingEntity spirit = find(p, entityId);
        if (spirit == null) return;
        Route.Story story = story(spirit);
        Route.Menu m = menu(p, spirit);
        if (story == null || !m.pressable()) {
            if (!m.info().isEmpty()) p.displayClientMessage(Component.literal("§7" + m.info()), true);
            return;
        }
        Route.State s = state(spirit);
        if (m.avail() == Route.Avail.START || m.avail() == Route.Avail.RETRY) {
            s = Route.begin(story, s, p.getUUID().toString());
            save(spirit, s);
            Route.Chapter c = story.chapter(s.done() + 1);
            p.displayClientMessage(Component.literal("§d" + story.title() + " - Chapter " + c.number() + ": " + c.title()), true);
        }
        run(p, spirit, story, s);
    }

    /** The step she's at: a scene to show, an outing to begin, a gift to ask for. */
    static void run(ServerPlayer p, LivingEntity spirit, Route.Story story, Route.State s) {
        Route.Step step = Route.current(story, s);
        Route.Names n = names(p, spirit);
        if (step instanceof Route.Scene scene) {
            show(p, spirit, story, s, scene.lines(), scene.options(), Route.token(s));
        } else if (step instanceof Route.Go go) {
            OUTINGS.put(spirit.getUUID(), p.getUUID());
            SpeechBubbles.say(spirit, Route.fill(go.ask(), n));
            p.displayClientMessage(Component.literal("§dTake " + n.her() + " " + Route.to(go.hint()) + ". She'll follow you."), true);
        } else if (step instanceof Route.Bring bring) {
            SpeechBubbles.say(spirit, Route.fill(bring.ask(), n));
            p.displayClientMessage(Component.literal("§dBring " + n.her() + " " + bring.hint() + ", and give it to her (right-click her with it)."), true);
        }
    }

    /** A scene to the player's screen: her lines (the flags pick them) and your answers, in her own voice if an AI is set up. */
    static void show(ServerPlayer p, LivingEntity spirit, Route.Story story, Route.State s, List<Route.Line> lines, List<Route.Option> options, int token) {
        Route.Names n = names(p, spirit);
        List<Route.Line> shown = Route.shown(lines, s.flags());
        List<String> speakers = new ArrayList<>(), texts = new ArrayList<>(), opts = new ArrayList<>(), replySpeakers = new ArrayList<>(), replyTexts = new ArrayList<>();
        List<Integer> replyOf = new ArrayList<>();
        List<Boolean> voiced = new ArrayList<>();          // which lines are hers (the AI may say them her way), lines then replies
        for (Route.Line l : shown) {
            speakers.add(Route.speaker(l.speaker(), n));
            texts.add(Route.fill(l.text(), n));
            voiced.add(l.speaker() == Route.Speaker.HER);
        }
        for (int i = 0; i < options.size(); i++) {
            Route.Option o = options.get(i);
            opts.add(Route.fill(o.text(), n));
            for (Route.Line l : Route.shown(o.reply(), s.flags())) {
                replyOf.add(i);
                replySpeakers.add(Route.speaker(l.speaker(), n));
                replyTexts.add(Route.fill(l.text(), n));
                voiced.add(l.speaker() == Route.Speaker.HER);
            }
        }
        Route.Chapter c = story.chapter(Math.min(s.done() + (s.active() ? 1 : 0), story.last()));
        String title = c == null ? story.title() : story.title() + " - " + c.title();
        Runnable send = () -> PacketDistributor.sendToPlayer(p, new OpenScenePayload(spirit.getId(), token, title, speakers, texts, opts, replyOf, replySpeakers, replyTexts));

        Route.Rules r = DateALiveConfig.routeRules();
        AiSettings ai = DateALiveConfig.aiSettings();
        MinecraftServer server = p.getServer();
        List<String> hers = new ArrayList<>();
        for (int i = 0; i < voiced.size(); i++) if (voiced.get(i)) hers.add(i < texts.size() ? texts.get(i) : replyTexts.get(i - texts.size()));
        if (!r.aiVoice() || ai.problem() != null || server == null || hers.isEmpty()) {
            send.run();
            return;
        }
        // her voice: one request for the whole scene; the written lines if it fails
        WAITING.add(p.getUUID());
        SpeechBubbles.thinking(spirit);
        SpiritPersonas.Persona persona = SpiritPersona.ensure(spirit);
        RoutePrompts.Who who = new RoutePrompts.Who(n.her(), persona.personality(), spirit.getPersistentData().getString("spirit_identity"), n.you(),
                GenderService.aiLine(p), story.title(), c == null ? "" : c.title(), DateEventService.memories(spirit, p.getUUID()),
                WorldSpots.at(p.serverLevel(), p.blockPosition()).describe());
        AiRequests.HttpCall call = AiRequests.build(ai, RoutePrompts.system(who), List.of(new AiRequests.ChatTurn(true, RoutePrompts.lines(hers))));
        AiHttp.post(call, ai.timeoutSeconds()).thenAccept(result -> server.execute(() -> {
            WAITING.remove(p.getUUID());
            AiRequests.Answer answer = result.status() == -1 ? new AiRequests.Answer(null, result.error(), false) : AiRequests.read(ai.provider(), result.status(), result.body());
            List<String> said = answer.ok() ? RoutePrompts.parse(answer.text(), hers.size()) : null;
            if (said == null) {
                if (!answer.ok()) LOG.warn("[Date A Live] {} could not voice her story: {}", ai.provider().label(), answer.error());
            } else {
                int k = 0;
                for (int i = 0; i < voiced.size(); i++) {
                    if (!voiced.get(i)) continue;
                    if (i < texts.size()) texts.set(i, said.get(k++));
                    else replyTexts.set(i - texts.size(), said.get(k++));
                }
            }
            if (p.isRemoved() || p.hasDisconnected()) return;
            send.run();
        }));
    }

    // =================================================================================================================
    // ANSWERS, PLACES AND GIFTS
    // =================================================================================================================

    /** Your answer to a scene (-1: read to the end of one without answers). */
    public static void choose(ServerPlayer p, int entityId, int token, int option) {
        LivingEntity spirit = find(p, entityId);
        if (spirit == null) return;
        Route.Story story = story(spirit);
        if (story == null) return;
        Route.State s = state(spirit);
        if (!s.partner().equals(p.getUUID().toString()) || token != Route.token(s) || !(Route.current(story, s) instanceof Route.Scene scene)) return;
        if (scene.options().isEmpty() ? option != -1 : option < 0 || option >= scene.options().size()) return;
        finish(p, spirit, story, Route.choose(s, scene, option));
    }

    /** A step is done: on to the next, or the chapter's done (and maybe her story). */
    static void finish(ServerPlayer p, LivingEntity spirit, Route.Story story, Route.State s) {
        Route.Rules r = DateALiveConfig.routeRules();
        long now = p.serverLevel().getGameTime();
        Route.State next = Route.advance(story, s, now);
        if (next.done() > s.done()) {
            Route.Chapter c = story.chapter(next.done());
            CompoundTag d = spirit.getPersistentData();
            d.putInt(ConversationService.AFFECTION, Math.min(100, d.getInt(ConversationService.AFFECTION) + Math.max(0, r.chapterAffection())));
            DateEventService.addMemory(spirit, p.getUUID(), c.memory());
            JournalService.record(p, spirit, null);
            ModAdvancements.award(p, "first_chapter");
            p.displayClientMessage(Component.literal("§dChapter " + c.number() + " complete: " + c.title()), true);
            if (next.ending() != Route.Ending.NONE) {
                Route.Ending e = Route.allowed(next.ending(), r);
                next = new Route.State(next.done(), false, 0, next.score(), next.base(), next.flags(), next.partner(), next.lastDone(), e, now);
                save(spirit, next);
                end(p, spirit, story, next, e);
                return;
            }
        }
        save(spirit, next);
        if (next.active()) run(p, spirit, story, next);
    }

    /** Her story's ending: its last words, then what it means. */
    static void end(ServerPlayer p, LivingEntity spirit, Route.Story story, Route.State s, Route.Ending e) {
        show(p, spirit, story, s, story.endings().getOrDefault(e, List.of()), List.of(), 0);
        Route.Names n = names(p, spirit);
        CompoundTag d = spirit.getPersistentData();
        switch (e) {
            case SEALED -> {
                d.putInt(ConversationService.AFFECTION, Math.max(100, d.getInt(ConversationService.AFFECTION)));
                ModAdvancements.award(p, "her_story");
                p.sendSystemMessage(Component.literal("§d" + story.title() + ": " + n.her() + " trusts you with her power. You can seal her now."));
            }
            case FRIENDS -> p.sendSystemMessage(Component.literal("§7" + story.title() + ": just friends, for now. Ask her again in "
                    + Route.days((long) Math.max(1, DateALiveConfig.routeRules().retryDays()) * Route.DAY) + "."));
            case LEFT -> {
                LEAVING.put(spirit.getUUID(), p.serverLevel().getGameTime() + LEAVE_TICKS);
                p.sendSystemMessage(Component.literal("§7" + story.title() + ": " + n.her() + " is leaving."));
            }
            case INVERTED -> {
                boolean fell = SpiritDeathHandler.forceNpcInversion(spirit, p, "§4" + n.her() + "'s heart broke. She has inverted!", InverseRules.Cause.BETRAYED);
                if (!fell) {
                    save(spirit, new Route.State(s.done(), false, 0, s.score(), s.base(), s.flags(), s.partner(), s.lastDone(), Route.Ending.LEFT, s.endedAt()));
                    LEAVING.put(spirit.getUUID(), p.serverLevel().getGameTime() + LEAVE_TICKS);
                }
            }
            default -> { }
        }
    }

    /** Each second: outings that have arrived, and spirits leaving for good. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        for (Map.Entry<UUID, UUID> o : new ArrayList<>(OUTINGS.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(o.getValue());
            if (p == null) { OUTINGS.remove(o.getKey()); continue; }
            if (!(p.serverLevel().getEntity(o.getKey()) instanceof LivingEntity spirit) || !spirit.isAlive()) continue;
            Route.Story story = story(spirit);
            Route.State s = state(spirit);
            if (story == null || !(Route.current(story, s) instanceof Route.Go go) || !s.partner().equals(p.getUUID().toString())) {
                OUTINGS.remove(o.getKey());
                continue;
            }
            if (spirit.distanceToSqr(p) > NEAR * NEAR || !go.place().matches(WorldSpots.at(p.serverLevel(), p.blockPosition()))) continue;
            OUTINGS.remove(o.getKey());
            p.serverLevel().sendParticles(ParticleTypes.HEART, spirit.getX(), spirit.getY() + 2, spirit.getZ(), 5, 0.4, 0.3, 0.4, 0.0);
            finish(p, spirit, story, s);
        }
        for (Map.Entry<UUID, Long> l : new ArrayList<>(LEAVING.entrySet())) {
            for (ServerLevel level : server.getAllLevels()) {
                if (!(level.getEntity(l.getKey()) instanceof LivingEntity spirit)) continue;
                if (level.getGameTime() < l.getValue()) break;
                level.sendParticles(ParticleTypes.END_ROD, spirit.getX(), spirit.getY() + 1, spirit.getZ(), 30, 0.4, 0.8, 0.4, 0.05);
                level.playSound(null, spirit.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.2F);
                spirit.discard();
                LEAVING.remove(l.getKey());
                break;
            }
        }
    }

    /** A gift she asked for: right-click her with it (enough of it in your hand). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(event.getTarget() instanceof LivingEntity spirit)) return;
        Route.Story story = story(spirit);
        if (story == null) return;
        Route.State s = state(spirit);
        if (!(Route.current(story, s) instanceof Route.Bring bring) || !s.partner().equals(p.getUUID().toString())) return;
        ItemStack held = p.getItemInHand(event.getHand());
        if (held.isEmpty() || !BuiltInRegistries.ITEM.getKey(held.getItem()).toString().equals(bring.item())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (held.getCount() < bring.count()) {
            p.displayClientMessage(Component.literal("§7She asked for " + bring.hint() + "."), true);
            return;
        }
        if (!p.getAbilities().instabuild) held.shrink(bring.count());
        p.level().playSound(null, spirit.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);
        finish(p, spirit, story, s);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        OUTINGS.values().removeIf(id::equals);
        WAITING.remove(id);
    }

    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        OUTINGS.clear();
        LEAVING.clear();
        WAITING.clear();
    }
}
