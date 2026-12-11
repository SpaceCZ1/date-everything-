package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.UUID;

/**
 * Demon Kings (the rules are in InverseRules): turning into one, her dark aura, breaking down instead of dying, the
 * rescue talk, and bringing her back.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class InverseService {
    private InverseService() {}

    public static final String INVERSE_OF = "inverse_of";             // a spirit without a canon inverse: her own angel
    public static final String CAUSE = "inverse_cause";
    public static final String BROKEN_UNTIL = "inverse_broken_until";
    public static final String BROKEN_BY = "inverse_broken_by";
    public static final String RESCUER = "rescue_talker";
    private static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "demon_king_health");
    private static final ResourceLocation DAMAGE_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "demon_king_damage");

    // =================================================================================================================
    // FALLING AND COMING BACK
    // =================================================================================================================

    /**
     * Turns her into a Demon King (flags, identity, stats, name). SpiritDeathHandler.forceNpcInversion does the rest
     * (the seal, the dress of the canon four, the dark spacequake). Returns false if she cannot invert.
     */
    public static boolean becomeDemonKing(LivingEntity spirit, InverseRules.Cause cause) {
        CompoundTag d = spirit.getPersistentData();
        String identity = d.getString("spirit_identity");
        if (!InverseRules.canInvert(identity, d.getBoolean("is_inverse"), DateALiveConfig.inverseRules())) return false;
        String canon = InverseRules.canonInverse(identity);
        d.putBoolean("is_inverse", true);
        d.putString(CAUSE, cause.name());
        d.putInt(ConversationService.AFFECTION, InverseRules.affectionAfterInversion(d.getInt(ConversationService.AFFECTION)));
        if (canon != null) {
            d.putString("spirit_identity", canon);
            d.remove(INVERSE_OF);
        } else {
            d.putString(INVERSE_OF, identity);
            boost(spirit, true);
        }
        clearBroken(spirit);
        spirit.setHealth(spirit.getMaxHealth());
        SpiritPersona.refreshName(spirit);
        return true;
    }

    /** The angel she will be again once purified (null if she is not a Demon King). */
    public static String purifiedIdentity(CompoundTag d) {
        String own = d.getString(INVERSE_OF);
        if (!own.isEmpty()) return own;
        return InverseRules.canonAngel(d.getString("spirit_identity"));
    }

    /** Removes everything the inversion added (not the identity: the caller sets that). */
    public static void clearInverse(LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        d.putBoolean("is_inverse", false);
        d.remove(INVERSE_OF);
        d.remove(CAUSE);
        clearBroken(spirit);
        boost(spirit, false);
    }

    /** Brings her back without sealing her. Returns her angel, or null if she was not a Demon King. */
    public static String purify(LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        String angel = purifiedIdentity(d);
        if (angel == null) return null;
        clearInverse(spirit);
        d.putString("spirit_identity", angel);
        d.putBoolean("is_rogue", false);
        SpiritPersona.refreshName(spirit);
        RouteService.purified(spirit);                                  // her story's last chapter can be lived again (docs/45)
        if (spirit instanceof SpiritEntity se) {
            se.setTarget(null);
            se.equipAstralDress(angel);
            se.applyBossStats(angel);
        }
        return angel;
    }

    /** Spirits without a canon inverse get stronger instead of changing into someone else. */
    private static void boost(LivingEntity spirit, boolean on) {
        AttributeInstance hp = spirit.getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance dmg = spirit.getAttribute(Attributes.ATTACK_DAMAGE);
        if (on) {
            if (hp != null) hp.addOrReplacePermanentModifier(new AttributeModifier(HEALTH_ID, 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            if (dmg != null) dmg.addOrReplacePermanentModifier(new AttributeModifier(DAMAGE_ID, 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        } else {
            if (hp != null) hp.removeModifier(HEALTH_ID);
            if (dmg != null) dmg.removeModifier(DAMAGE_ID);
            if (spirit.getHealth() > spirit.getMaxHealth()) spirit.setHealth(spirit.getMaxHealth());
        }
    }

    // =================================================================================================================
    // BREAKING DOWN INSTEAD OF DYING
    // =================================================================================================================

    public static boolean broken(LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        return d.getBoolean("is_inverse") && (d.getLong(BROKEN_UNTIL) > 0 || !d.getString(RESCUER).isEmpty());
    }

    /** Runs before SpiritDeathHandler: the first defeat breaks her instead. Strike her while she is broken, and she dies. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity spirit = event.getEntity();
        if (spirit.level().isClientSide() || !(spirit instanceof SpiritEntity)) return;
        CompoundTag d = spirit.getPersistentData();
        if (!d.getBoolean("is_inverse") || broken(spirit)) return;
        event.setCanceled(true);
        long now = spirit.level().getGameTime();
        spirit.setHealth(spirit.getMaxHealth() * InverseRules.BROKEN_HEALTH);
        d.putLong(BROKEN_UNTIL, now + DateALiveConfig.inverseRules().brokenTicks());
        ServerPlayer by = event.getSource().getEntity() instanceof ServerPlayer p ? p : null;
        if (by != null) d.putString(BROKEN_BY, by.getUUID().toString());
        holdStill(spirit);
        ServerLevel level = (ServerLevel) spirit.level();
        level.sendParticles(ParticleTypes.SOUL, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 30, 0.6, 0.8, 0.6, 0.05);
        level.playSound(null, spirit.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.2F, 0.6F);
        String name = SpiritPersona.name(spirit);
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(spirit) <= 32 * 32) {
                p.sendSystemMessage(Component.literal("§5" + name + "'s Qlipha cracks and she collapses. Talk to her now to reach her heart, "
                        + "or strike her down for good. (" + DateALiveConfig.inverseRules().brokenTicks() / 20 + "s)"));
            }
        }
        InverseRules.Cause cause = InverseRules.Cause.of(d.getString(CAUSE));
        if (by != null) {
            SpiritChatter.speak(by, spirit, ChatterPrompts.broken(cause), SpiritLines.pick(SpiritLines.BROKEN, SpiritChatter::random), null);
        } else {
            SpeechBubbles.say(spirit, SpiritLines.pick(SpiritLines.BROKEN, SpiritChatter::random));
        }
    }

    /** While broken she attacks nobody. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && event.getEntity() instanceof SpiritEntity && broken(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** The dark aura, the darkness around an angry Demon King, and her time while broken. */
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof SpiritEntity spirit) || spirit.level().isClientSide() || spirit.tickCount % 10 != 0) return;
        CompoundTag d = spirit.getPersistentData();
        if (!d.getBoolean("is_inverse")) return;
        ServerLevel level = (ServerLevel) spirit.level();
        level.sendParticles(ParticleTypes.SQUID_INK, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 4, 0.4, 0.7, 0.4, 0.01);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, spirit.getX(), spirit.getY() + 0.2, spirit.getZ(), 2, 0.4, 0.1, 0.4, 0.01);

        if (broken(spirit)) {
            holdStill(spirit);
            long until = d.getLong(BROKEN_UNTIL);
            if (d.getString(RESCUER).isEmpty() && until > 0 && level.getGameTime() >= until) {
                recover(spirit, null, "§c" + SpiritPersona.name(spirit) + " pulls herself up again. Her despair runs deeper...");
            }
            return;
        }
        if (spirit.getTarget() != null && spirit.tickCount % 40 == 0) {
            for (Player p : level.players()) {
                if (p.distanceToSqr(spirit) <= 16 * 16) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            }
        }
    }

    private static void holdStill(LivingEntity spirit) {
        spirit.getPersistentData().putInt("interaction_ticks", Math.max(40, spirit.getPersistentData().getInt("interaction_ticks")));
        spirit.setPose(Pose.CROUCHING);                    // she kneels
        if (spirit instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }

    private static void clearBroken(LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        d.remove(BROKEN_UNTIL);
        d.remove(BROKEN_BY);
        d.remove(RESCUER);
        if (spirit.getPose() == Pose.CROUCHING) spirit.setPose(Pose.STANDING);
    }

    /** She gets up and fights again (time ran out, or the talk failed). */
    private static void recover(LivingEntity spirit, ServerPlayer target, String message) {
        String brokenBy = spirit.getPersistentData().getString(BROKEN_BY);
        clearBroken(spirit);
        spirit.setHealth(Math.max(spirit.getHealth(), spirit.getMaxHealth() * InverseRules.RECOVER_HEALTH));
        if (spirit.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SQUID_INK, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 40, 0.8, 1.0, 0.8, 0.1);
            level.playSound(null, spirit.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 1.0F, 1.2F);
            ServerPlayer who = target;
            if (who == null && !brokenBy.isEmpty() && level.getServer() != null) {
                try {
                    who = level.getServer().getPlayerList().getPlayer(UUID.fromString(brokenBy));
                } catch (IllegalArgumentException ignored) {
                    who = null;
                }
            }
            if (who != null) {
                who.sendSystemMessage(Component.literal(message));
                if (spirit instanceof Mob mob) mob.setTarget(who);
            }
        }
    }

    // =================================================================================================================
    // THE RESCUE TALK (TalkService calls these)
    // =================================================================================================================

    /** She is broken: talking to her now is the rescue. */
    public static boolean rescueReady(ServerPlayer player, LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        String talker = d.getString(RESCUER);
        return broken(spirit) && (talker.isEmpty() || talker.equals(player.getUUID().toString()));
    }

    /** Why a normal talk is not possible (null = it is). */
    public static String talkBlocked(ServerPlayer player, LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        if (!d.getBoolean("is_inverse")) return null;
        if (!broken(spirit)) return "She is lost in despair and won't listen. Beat her first: she won't die from it, she'll break down.";
        if (!rescueReady(player, spirit)) return "Someone else is trying to reach her right now.";
        return null;
    }

    public static void talkStarted(ServerPlayer player, LivingEntity spirit) {
        if (rescueReady(player, spirit)) spirit.getPersistentData().putString(RESCUER, player.getUUID().toString());
    }

    public static boolean inRescue(ServerPlayer player, LivingEntity spirit) {
        return broken(spirit) && player.getUUID().toString().equals(spirit.getPersistentData().getString(RESCUER));
    }

    /** The conversation window's notice for the rescue talk. */
    public static String notice() {
        return InverseRules.notice(DateALiveConfig.inverseRules());
    }

    /** What her AI is told (empty when this is not a rescue). */
    public static String aiLine(ServerPlayer player, LivingEntity spirit) {
        if (!inRescue(player, spirit)) return "";
        return InverseRules.aiLine(InverseRules.Cause.of(spirit.getPersistentData().getString(CAUSE)), player.getName().getString());
    }

    /**
     * The talk ended. Returns true if it brought her back (she is purified and, if possible, sealed to the player again).
     * Nothing said: she keeps waiting a little longer. Not enough: she gets up and fights.
     */
    public static boolean talkFinished(ServerPlayer player, LivingEntity spirit, int good, int bad, boolean walkedOut, boolean saidSomething) {
        if (!inRescue(player, spirit)) return false;
        CompoundTag d = spirit.getPersistentData();
        if (!saidSomething) {
            d.remove(RESCUER);
            d.putLong(BROKEN_UNTIL, spirit.level().getGameTime() + InverseRules.RESUME_TICKS);
            return false;
        }
        if (!InverseRules.rescued(good, bad, walkedOut, DateALiveConfig.inverseRules())) {
            recover(spirit, player, "§cYour words didn't reach her. She's fighting again: beat her and try once more.");
            SpiritChatter.speak(player, spirit, ChatterPrompts.rescueFailed(), SpiritLines.pick(SpiritLines.RESCUE_FAILED, SpiritChatter::random), null);
            return false;
        }
        bringBack(player, spirit);
        return true;
    }

    private static void bringBack(ServerPlayer player, LivingEntity spirit) {
        CompoundTag d = spirit.getPersistentData();
        String name = SpiritPersona.name(spirit);
        clearBroken(spirit);
        d.putInt(ConversationService.AFFECTION, 100);
        if (DatingAndSealingSystem.sealingProblem(player, spirit) == null) {
            DatingAndSealingSystem.executeSealing(player, spirit);           // purifies her too, and she is yours again
        } else {
            purify(spirit);
            d.putInt(ConversationService.AFFECTION, 60);
        }
        spirit.setHealth(spirit.getMaxHealth());
        DateEventService.addMemory(spirit, player.getUUID(), "the day you reached her through her despair and brought her back");
        ModAdvancements.award(player, "demon_king_rescue");
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, spirit.getX(), spirit.getY() + 1.0, spirit.getZ(), 60, 0.6, 1.0, 0.6, 0.4);
        level.playSound(null, spirit.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (player.getServer() != null) {
            player.getServer().getPlayerList().broadcastSystemMessage(Component.literal("§d[System] " + player.getName().getString()
                    + " reached " + name + "'s heart and brought her back from despair!"), false);
        }
        SpiritChatter.speak(player, spirit, ChatterPrompts.rescued(player.getName().getString()),
                SpiritLines.pick(SpiritLines.RESCUED, SpiritChatter::random), null);
        JournalService.record(player, spirit, null);
    }
}
