package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Dates (the rules are in DatePlan). Ask her out from the dating menu, she names a kind of place and follows you
 * (DateFollowGoal); get there together and the next conversation with her is the date.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class DateService {
    private DateService() {}

    private static final Map<UUID, DatePlan> BY_PLAYER = new HashMap<>();
    private static final Map<UUID, UUID> PLAYER_OF_SPIRIT = new HashMap<>();

    /** The server stopped (in single player: you left the world): its dates are forgotten (docs/38). */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        BY_PLAYER.clear();
        PLAYER_OF_SPIRIT.clear();
    }
    private static final String LAST_DATE = "last_date_time";

    /** What the dating menu shows about dates. state: one of the MENU_ constants. */
    public record MenuState(int state, String info) {}
    public static final int MENU_CAN_ASK = 0, MENU_GOING = 1, MENU_ARRIVED = 2, MENU_WAIT = 3, MENU_NO = 4;

    // =================================================================================================================
    // ASKING
    // =================================================================================================================

    public static void ask(ServerPlayer player, LivingEntity spirit) {
        long now = player.level().getGameTime();
        CompoundTag data = spirit.getPersistentData();
        DatePlan.Rules rules = DateALiveConfig.dateRules();
        String no = DatePlan.refusal(rules, data.getInt(ConversationService.AFFECTION), data.getBoolean(ConversationService.IS_SEALED),
                data.getBoolean("is_rogue"), data.getLong(LAST_DATE), now, BY_PLAYER.containsKey(player.getUUID()),
                PLAYER_OF_SPIRIT.containsKey(spirit.getUUID()));
        if (no != null) {
            player.displayClientMessage(Component.literal("§c" + no), true);
            player.level().playSound(null, spirit.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F);
            return;
        }
        SpiritPersonas.Persona persona = SpiritPersona.ensure(spirit);
        DatePlace place = DatePlace.pick(persona.personality(), bound -> spirit.getRandom().nextInt(bound));
        DatePlan plan = new DatePlan(player.getUUID(), spirit.getUUID(), place, now, rules);
        BY_PLAYER.put(player.getUUID(), plan);
        PLAYER_OF_SPIRIT.put(spirit.getUUID(), player.getUUID());
        data.putLong(LAST_DATE, now);
        data.putInt("interaction_ticks", 0);                 // she has to be free to walk with you
        if (spirit instanceof Mob mob) mob.setTarget(null);

        String name = persona.name();
        SpiritChatter.speak(player, spirit, ChatterPrompts.dateAsked(player.getName().getString(), place),
                SpiritLines.fill(SpiritLines.pick(SpiritLines.DATE_ASKED, SpiritChatter::random), player.getName().getString(), "", place.phrase), null);
        player.displayClientMessage(Component.literal("§d" + name + " wants to see " + place.phrase + ". Take her there within "
                + (rules.timeLimitTicks() / 1200) + " minutes!"), true);
        JournalService.record(player, spirit, null);
    }

    // =================================================================================================================
    // EVERY SECOND
    // =================================================================================================================

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0 || BY_PLAYER.isEmpty()) return;
        for (DatePlan plan : new ArrayList<>(BY_PLAYER.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(plan.player);
            if (player == null) {
                end(plan);
                continue;
            }
            long now = player.level().getGameTime();
            Entity found = player.serverLevel().getEntity(plan.spirit);
            LivingEntity spirit = found instanceof LivingEntity l && l.isAlive() ? l : null;
            if (spirit == null) {                            // not here (another dimension, or not loaded): the clock still runs
                if (plan.check(now, false, null) != DatePlan.Event.NONE) end(plan);
                continue;
            }
            boolean together = spirit.distanceToSqr(player) <= DatePlan.TOGETHER_DISTANCE * DatePlan.TOGETHER_DISTANCE;
            WorldSpot spot = WorldSpots.at(player.serverLevel(), spirit.blockPosition());
            switch (plan.check(now, together, spot)) {
                case ARRIVED -> arrived(player, spirit, plan);
                case MISSED -> missed(player, spirit, plan);
                case LAPSED -> {
                    SpeechBubbles.say(spirit, SpiritLines.pick(SpiritLines.DATE_LAPSED, SpiritChatter::random));
                    end(plan);
                }
                case NONE -> { }
            }
        }
    }

    private static void arrived(ServerPlayer player, LivingEntity spirit, DatePlan plan) {
        String name = SpiritPersona.name(spirit);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.HEART, spirit.getX(), spirit.getY() + 2.0, spirit.getZ(), 5, 0.6, 0.4, 0.6, 0);
        level.playSound(null, spirit.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 1.2F);
        player.displayClientMessage(Component.literal("§dYou made it to " + plan.place.phrase + "! Talk to " + name + " for your date."), true);
        SpiritChatter.speak(player, spirit, ChatterPrompts.dateArrived(plan.place),
                SpiritLines.pick(SpiritLines.DATE_ARRIVED, SpiritChatter::random), null);
        DateEventService.arrived(player, spirit, plan);       // maybe something happens there in a moment
    }

    private static void missed(ServerPlayer player, LivingEntity spirit, DatePlan plan) {
        DatePlan.Rules rules = DateALiveConfig.dateRules();
        CompoundTag data = spirit.getPersistentData();
        int affection = data.getInt(ConversationService.AFFECTION) - rules.missPenalty();
        data.putInt(ConversationService.AFFECTION, affection);
        String name = SpiritPersona.name(spirit);
        player.displayClientMessage(Component.literal("§c" + name + " is disappointed: you never got to " + plan.place.phrase
                + ". Affection -" + rules.missPenalty() + " (now " + affection + ")"), true);
        SpiritChatter.speak(player, spirit, ChatterPrompts.dateMissed(plan.place),
                SpiritLines.fill(SpiritLines.pick(SpiritLines.DATE_MISSED, SpiritChatter::random), player.getName().getString(), "", plan.place.phrase), null);
        end(plan);
        AffectionDecayHandler.refreshMood(spirit, player);
        JournalService.record(player, spirit, null);
    }

    private static void end(DatePlan plan) {
        plan.end();
        BY_PLAYER.remove(plan.player, plan);
        PLAYER_OF_SPIRIT.remove(plan.spirit, plan.player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DatePlan plan = BY_PLAYER.get(event.getEntity().getUUID());
        if (plan != null) end(plan);
    }

    // =================================================================================================================
    // FOR OTHER CLASSES
    // =================================================================================================================

    /** The date this player is on, or null (read only; for tests and other classes in this package). */
    static DatePlan planOf(ServerPlayer player) {
        return BY_PLAYER.get(player.getUUID());
    }

    /** The player this spirit is on a date with (DateFollowGoal follows them), or null. */
    public static UUID partnerOf(LivingEntity spirit) {
        return PLAYER_OF_SPIRIT.get(spirit.getUUID());
    }

    /** The spirit this player is on a date with, or null. */
    public static UUID partnerSpirit(ServerPlayer player) {
        DatePlan plan = BY_PLAYER.get(player.getUUID());
        return plan == null ? null : plan.spirit;
    }

    /** You are at the date spot with her: the next talk is the date (and ignores the usual wait between talks). */
    public static boolean dateTalkReady(ServerPlayer player, LivingEntity spirit) {
        DatePlan plan = BY_PLAYER.get(player.getUUID());
        return plan != null && plan.spirit.equals(spirit.getUUID()) && plan.arrived();
    }

    /** A line for the conversation window, and for the AI, when the talk is the date. */
    public static String dateNotice(ServerPlayer player) {
        DatePlan plan = BY_PLAYER.get(player.getUUID());
        return plan == null ? "" : "Your date at " + plan.place.phrase + ".";
    }

    public static String dateLineForAi(ServerPlayer player) {
        DatePlan plan = BY_PLAYER.get(player.getUUID());
        if (plan == null || plan.phase() != DatePlan.Phase.TALKING) return "";
        return "You are on a date with " + player.getName().getString() + ": they took you to " + plan.place.phrase
                + ", just as you asked. Enjoy it, and talk about the place.";
    }

    public static void talkStarted(ServerPlayer player, LivingEntity spirit) {
        if (dateTalkReady(player, spirit)) BY_PLAYER.get(player.getUUID()).startTalk();
    }

    /**
     * The conversation with her ended. If it was the date: returns the bonus (0 if she walked out or nothing was said),
     * records the date in the journal and ends the date. Otherwise returns 0.
     */
    public static int talkFinished(ServerPlayer player, LivingEntity spirit, boolean walkedOut, boolean saidSomething) {
        DatePlan plan = BY_PLAYER.get(player.getUUID());
        if (plan == null || !plan.spirit.equals(spirit.getUUID()) || plan.phase() != DatePlan.Phase.TALKING) return 0;
        if (!saidSomething) {                                 // the window closed at once: she keeps waiting at the spot
            plan.talkCancelled();
            return 0;
        }
        int bonus = DifficultyService.affection(plan.finishTalk(walkedOut, true, DateALiveConfig.dateRules()));
        end(plan);
        if (!walkedOut) ModAdvancements.award(player, "first_date");
        String place = plan.place.label;
        JournalService.record(player, spirit, e -> {
            e.dates++;
            e.lastDatePlace = place;
        });
        return bonus;
    }

    /** The date talk was cut short (she was gone, or the result could not be used): she waits at the spot again. */
    public static void talkInterrupted(ServerPlayer player) {
        DatePlan plan = BY_PLAYER.get(player.getUUID());
        if (plan != null) plan.talkCancelled();
    }

    /** The date bonus a talk with her would earn right now (shown in the conversation window), or 0. */
    public static int bonusFor(ServerPlayer player, LivingEntity spirit) {
        DatePlan plan = BY_PLAYER.get(player.getUUID());
        return plan != null && dateTalkReady(player, spirit) ? DifficultyService.affection(plan.bonus(DateALiveConfig.dateRules())) : 0;
    }

    public static MenuState menuState(ServerPlayer player, LivingEntity spirit) {
        DatePlan mine = BY_PLAYER.get(player.getUUID());
        long now = player.level().getGameTime();
        if (mine != null && mine.spirit.equals(spirit.getUUID())) {
            String busy = DateEventService.busy(player, spirit);
            if (busy != null) return new MenuState(MENU_GOING, busy);
            if (mine.arrived()) return new MenuState(MENU_ARRIVED, "You're here! Talk to her.");
            return new MenuState(MENU_GOING, "Take her to " + mine.place.label + " (" + minutes(mine.ticksLeft(now)) + " min)");
        }
        CompoundTag data = spirit.getPersistentData();
        DatePlan.Rules rules = DateALiveConfig.dateRules();
        String no = DatePlan.refusal(rules, data.getInt(ConversationService.AFFECTION), data.getBoolean(ConversationService.IS_SEALED),
                data.getBoolean("is_rogue"), data.getLong(LAST_DATE), now, mine != null, PLAYER_OF_SPIRIT.containsKey(spirit.getUUID()));
        if (no == null) return new MenuState(MENU_CAN_ASK, "");
        long wait = DatePlan.cooldownLeft(rules, data.getLong(LAST_DATE), now);
        if (wait > 0 && mine == null && !PLAYER_OF_SPIRIT.containsKey(spirit.getUUID()) && no.contains("time before")) {
            return new MenuState(MENU_WAIT, "Date again in " + minutes(wait) + " min");
        }
        return new MenuState(MENU_NO, no);
    }

    /** For the journal: "Taking her to a beach (8 min left)", "At the date spot: talk to her!", or "". */
    public static String journalInfo(ServerPlayer player, UUID spirit) {
        DatePlan plan = BY_PLAYER.get(player.getUUID());
        if (plan == null || !plan.spirit.equals(spirit)) return "";
        if (plan.arrived() || plan.phase() == DatePlan.Phase.TALKING) {
            ServerLevel level = player.serverLevel();
            String busy = level.getEntity(spirit) instanceof LivingEntity she ? DateEventService.busy(player, she) : null;
            if (busy != null) return "On your date at " + plan.place.phrase + ": " + busy.toLowerCase(java.util.Locale.ROOT) + "!";
            return "On your date at " + plan.place.phrase + ": talk to her!";
        }
        return "Date: take her to " + plan.place.phrase + " (" + minutes(plan.ticksLeft(player.level().getGameTime())) + " min left)";
    }

    private static long minutes(long ticks) {
        return Math.max(1, (ticks + 1199) / 1200);
    }
}
