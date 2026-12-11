package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A player Spirit inverting by choice (docs/42; the rules are in Qlipha): turning, the power fading every second, burning out,
 * dying while inverted (the crystal lost), and an ally reaching her (she stays a Spirit).
 *
 * <ul>
 *   <li>QLIPHA_TOTAL is set while she's inverted (how long it lasts), QLIPHA_LEFT counts down once a second. IS_INVERSE is set
 *       too, so she can't be dated or sealed or start a Resonance Ritual while it lasts.</li>
 *   <li>Her Spirit stays hers (her skills, her tree); the four with a Demon King of their own wear its dress
 *       (SpiritFormEvents asks {@link #dress}).</li>
 *   <li>Reaching her: either of them right-clicks the other, the other right-clicks back in time; then they stay close.</li>
 * </ul>
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class QliphaService {
    private QliphaService() {}

    public static final ResourceKey<DamageType> BURNOUT = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "qlipha_burnout"));
    static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "qlipha_health");
    static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "qlipha_speed");

    /** A hand held out: who to whom, and when. Keyed by the inverted one. */
    record Offer(UUID other, UUID by, long at) {}

    /** Holding on: with whom, for how long. Keyed by the inverted one. */
    static final class Hold {
        final UUID other;
        int ticks;

        Hold(UUID other) {
            this.other = other;
        }
    }

    static final Map<UUID, Offer> OFFERS = new HashMap<>();
    static final Map<UUID, Hold> HOLDS = new HashMap<>();

    // =================================================================================================================
    // STATE
    // =================================================================================================================

    public static boolean inverted(Player p) {
        return p.getData(DateALiveMod.QLIPHA_TOTAL) > 0;
    }

    /** How much is left: 1 at the start, 0 at the end (0 when she isn't inverted). */
    public static double meter(Player p) {
        return inverted(p) ? Qlipha.meter(p.getData(DateALiveMod.QLIPHA_LEFT), p.getData(DateALiveMod.QLIPHA_TOTAL)) : 0;
    }

    /** The dress she wears (SpiritFormEvents): her Demon King's, for the four that have one, while she's inverted. */
    public static String dress(Player p, String spirit) {
        return Qlipha.dress(spirit, inverted(p), DateALiveConfig.qliphaRules());
    }

    /** A skill's cost (SpiritProgress.cost): less while she's inverted. */
    public static int cost(Player p, int cost) {
        return inverted(p) ? Qlipha.cost(cost, meter(p), DateALiveConfig.qliphaRules()) : cost;
    }

    /** A skill's recharge (SpiritProgress.cast): shorter while she's inverted. */
    public static int cooldown(Player p, int ticks) {
        return inverted(p) ? Qlipha.cooldown(ticks, meter(p), DateALiveConfig.qliphaRules()) : ticks;
    }

    /** Why she can't invert now (null: she can). */
    public static String refusal(Player p) {
        long again = p.getData(DateALiveMod.QLIPHA_AGAIN);
        return Qlipha.refusal(DateALiveConfig.qliphaRules(), p.getData(DateALiveMod.SPIRIT_TYPE), !p.getData(DateALiveMod.SEALED_SPIRITS).isEmpty(),
                p.getData(DateALiveMod.IS_INVERSE) && !inverted(p), inverted(p), p.getData(DateALiveMod.IS_TRANSFORMED), p.level().getGameTime(), again);
    }

    // =================================================================================================================
    // INVERTING
    // =================================================================================================================

    /** She inverts (InvertPayload, after the confirm). Returns why not, or null. */
    public static String invert(ServerPlayer p) {
        if (WizardProgress.isWizard(p)) return "Only a Spirit can invert.";
        String why = refusal(p);
        if (why != null) {
            p.displayClientMessage(Component.literal("§c" + why), true);
            return why;
        }
        Qlipha.Rules r = DateALiveConfig.qliphaRules();
        int total = Qlipha.total(r);
        p.setData(DateALiveMod.QLIPHA_TOTAL, total);
        p.setData(DateALiveMod.QLIPHA_LEFT, total);
        p.setData(DateALiveMod.IS_INVERSE, true);
        OFFERS.remove(p.getUUID());
        HOLDS.remove(p.getUUID());
        apply(p, 1.0, r);
        p.setHealth(p.getMaxHealth());
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + 1.0, p.getZ(), 300, 3.0, 3.0, 3.0, 0.2);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1.0, p.getZ(), 100, 2.0, 2.0, 2.0, 0.1);
        level.sendParticles(ParticleTypes.ELDER_GUARDIAN, p.getX(), p.getY() + 1.0, p.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 3.0F, 0.6F);
        p.sendSystemMessage(Component.literal("§5Your crystal turns into a Qlipha. The power floods in... and it's already burning away. "
                + Qlipha.clock(total) + " left. An ally can still reach you: right-click each other, then stay close."));
        if (r.announce()) broadcast(p.getServer(), "§5[System] " + Qlipha.announced(p.getName().getString(), GenderService.addressed(p), r));
        if (r.alertAst()) AstRaidService.raiseNear(level, p.blockPosition(), 64, AstAlert.Cause.DEMON_KING);
        ModAdvancements.award(p, "inverted");
        return null;
    }

    /** Her health and speed for this much left (transient: put back every second, and after a respawn or a login). */
    static void apply(Player p, double m, Qlipha.Rules r) {
        AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.addOrUpdateTransientModifier(new AttributeModifier(HEALTH_ID, Qlipha.health(m, r), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED_ID, Qlipha.speed(m, r), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    static void unapply(Player p) {
        AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.removeModifier(HEALTH_ID);
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_ID);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    /** Everything inverting set, gone (not the crystal: the callers decide that). */
    static void clear(Player p) {
        p.setData(DateALiveMod.QLIPHA_TOTAL, 0);
        p.setData(DateALiveMod.QLIPHA_LEFT, 0);
        p.setData(DateALiveMod.IS_INVERSE, false);
        OFFERS.remove(p.getUUID());
        HOLDS.remove(p.getUUID());
        unapply(p);
    }

    // =================================================================================================================
    // EVERY SECOND
    // =================================================================================================================

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.isAlive() || !inverted(p)) return;
        Qlipha.Rules r = DateALiveConfig.qliphaRules();
        holding(p, r);
        if (p.tickCount % 20 != 0) return;
        int total = p.getData(DateALiveMod.QLIPHA_TOTAL);
        int before = p.getData(DateALiveMod.QLIPHA_LEFT), left = Math.max(0, before - 20);
        p.setData(DateALiveMod.QLIPHA_LEFT, left);
        double m = Qlipha.meter(left, total);
        apply(p, m, r);
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + 1.0, p.getZ(), 6, 0.4, 0.7, 0.4, 0.01);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 0.2, p.getZ(), (int) Math.ceil(4 * m), 0.4, 0.1, 0.4, 0.01);
        boolean failing = Qlipha.failing(m, r);
        if (failing && !Qlipha.failing(Qlipha.meter(before, total), r)) {
            p.sendSystemMessage(Component.literal("§4The Qlipha is burning out: your max health is shrinking. " + Qlipha.clock(left) + " left."));
        }
        if (failing && left > 0) {
            level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (left <= 30 * 20 && before > 30 * 20) p.sendSystemMessage(Component.literal("§430 seconds."));
        }
        if (left <= 0) burnOut(p);
    }

    /** The time ran out: she dies (and the death takes her crystal). In creative she's human again, her crystals given back. */
    static void burnOut(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) {
            loseCrystal(p, true, "§4The Qlipha burned out. You're human again (creative: your crystal is back).");
            return;
        }
        DamageSource source = new DamageSource(p.serverLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BURNOUT));
        p.hurt(source, Float.MAX_VALUE);
        if (p.isAlive() && inverted(p)) p.kill();                // something stopped it (another mod): she still dies
    }

    // =================================================================================================================
    // DYING WHILE INVERTED
    // =================================================================================================================

    /** Any death while inverted (the burnout or anything else) loses her crystal: she comes back human. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !inverted(p)) return;
        boolean burnedOut = p.getData(DateALiveMod.QLIPHA_LEFT) <= 0 || event.getSource().is(BURNOUT);
        PlayerGender.Kind k = GenderService.addressed(p);                    // as she was: inverted, before she's human again
        loseCrystal(p, p.isCreative(), burnedOut ? "§4The Qlipha burned you out. Your crystal is gone: you're human again."
                : "§4You fell while inverted. Your crystal is gone: you're human again.");
        if (DateALiveConfig.qliphaRules().announce()) {
            broadcast(p.getServer(), "§4[System] " + p.getName().getString() + (burnedOut ? " burned out." : " fell while inverted.") + " "
                    + PlayerGender.Kind.cap(k.possessive) + " crystal is gone.");
        }
    }

    /** Back to a plain human, as the Purification Seal does; in creative her crystals come back. */
    static void loseCrystal(ServerPlayer p, boolean back, String message) {
        java.util.List<String> crystals = new java.util.ArrayList<>();
        for (String s : new String[]{p.getData(DateALiveMod.SPIRIT_TYPE), p.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE), p.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE)}) {
            if (s != null && !s.isEmpty() && !s.equals("none") && !crystals.contains(s)) crystals.add(s);
        }
        clear(p);
        PurificationSealItem.release(p);
        if (back) {
            for (String identity : crystals) {
                Item crystal = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(CrystalRelease.crystalId(identity)));
                if (crystal != Items.AIR) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(crystal));
            }
        }
        p.sendSystemMessage(Component.literal(message));
    }

    // =================================================================================================================
    // REACHING HER
    // =================================================================================================================

    /**
     * Right-clicking a player: an inverted one and anyone else, either way round. The first holds out a hand, the other takes it.
     * Before the dating menu's handler, which would otherwise answer her click ("True Spirits cannot seal others").
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer clicker) || !(event.getTarget() instanceof ServerPlayer other)) return;
        ServerPlayer her = inverted(other) ? other : inverted(clicker) ? clicker : null;
        if (her == null || clicker == other) return;
        ServerPlayer ally = her == other ? clicker : other;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        reach(her, ally, clicker, her.level().getGameTime());
    }

    /** One of them reached out (clicker). Returns true when they now hold on. */
    static boolean reach(ServerPlayer her, ServerPlayer ally, ServerPlayer clicker, long now) {
        Qlipha.Rules r = DateALiveConfig.qliphaRules();
        if (inverted(ally)) {
            clicker.displayClientMessage(Component.literal("§cYou're both inverted: neither of you can pull the other back."), true);
            return false;
        }
        Hold hold = HOLDS.get(her.getUUID());
        if (hold != null && hold.other.equals(ally.getUUID())) return true;           // already holding on
        Offer offer = OFFERS.get(her.getUUID());
        if (offer != null && offer.other().equals(ally.getUUID()) && !offer.by().equals(clicker.getUUID()) && Qlipha.handOpen(now, offer.at(), r)) {
            OFFERS.remove(her.getUUID());
            HOLDS.put(her.getUUID(), new Hold(ally.getUUID()));
            String hold1 = "§dYou take each other's hand. Stay within " + Math.max(1, r.reachRange()) + " blocks for " + Math.max(1, r.reachSeconds()) + " seconds.";
            her.sendSystemMessage(Component.literal(hold1));
            ally.sendSystemMessage(Component.literal(hold1));
            return true;
        }
        OFFERS.put(her.getUUID(), new Offer(ally.getUUID(), clicker.getUUID(), now));
        ServerPlayer waiting = clicker == her ? ally : her;
        int s = Math.max(1, r.handSeconds());
        if (clicker == her) {
            PlayerGender.Kind k = GenderService.addressed(her);
            waiting.sendSystemMessage(Component.literal("§d" + her.getName().getString() + " reaches out to you. Right-click " + k.object + " within " + s
                    + " seconds to take " + k.possessive + " hand."));
        } else {
            PlayerGender.Kind k = GenderService.addressed(ally);
            waiting.sendSystemMessage(Component.literal("§d" + ally.getName().getString() + " reaches out to you. Right-click " + k.object + " within " + s
                    + " seconds to take " + k.possessive + " hand, and the Qlipha lets go of you."));
        }
        clicker.displayClientMessage(Component.literal("§dYou reach out to " + waiting.getName().getString() + "..."), true);
        return false;
    }

    /** Every tick while they hold on: still close, still there? Brought back once they've held on long enough. */
    static void holding(ServerPlayer her, Qlipha.Rules r) {
        Hold hold = HOLDS.get(her.getUUID());
        if (hold == null) return;
        MinecraftServer server = her.getServer();
        ServerPlayer ally = server == null ? null : server.getPlayerList().getPlayer(hold.other);
        if (ally == null || !ally.isAlive() || ally.level() != her.level() || !Qlipha.close(ally.distanceToSqr(her), r)) {
            let(her, ally, "§cThe hand slipped away. Reach out again.");
            return;
        }
        hold.ticks++;
        int need = Qlipha.reachTicks(r);
        if (hold.ticks >= need) {
            HOLDS.remove(her.getUUID());
            bringBack(her, ally);
            return;
        }
        if (hold.ticks % 20 == 0) {
            String bar = "§dHolding on: " + hold.ticks / 20 + " / " + need / 20 + " s";
            her.displayClientMessage(Component.literal(bar), true);
            ally.displayClientMessage(Component.literal(bar), true);
        }
    }

    /** They let go (too far, gone, or one hurt the other). */
    static void let(ServerPlayer her, ServerPlayer ally, String message) {
        HOLDS.remove(her.getUUID());
        her.displayClientMessage(Component.literal(message), true);
        if (ally != null) ally.displayClientMessage(Component.literal(message), true);
    }

    /** Her power and her guard (blows and skills alike, as she deals or takes them); one of them hurting the other lets go. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getSource().is(BURNOUT)) return;
        float amount = event.getAmount();
        Qlipha.Rules r = DateALiveConfig.qliphaRules();
        if (event.getSource().getEntity() instanceof Player attacker && attacker != victim && inverted(attacker)) {
            amount *= (float) Qlipha.damage(meter(attacker), r);
            if (attacker instanceof ServerPlayer her && victim instanceof ServerPlayer ally) brokenBy(her, ally);
        }
        if (victim instanceof Player p && inverted(p)) {
            amount *= (float) Qlipha.guard(meter(p), r);
            if (p instanceof ServerPlayer her && event.getSource().getEntity() instanceof ServerPlayer ally) brokenBy(her, ally);
        }
        event.setAmount(amount);
    }

    private static void brokenBy(ServerPlayer her, ServerPlayer ally) {
        Hold hold = HOLDS.get(her.getUUID());
        if (hold != null && hold.other.equals(ally.getUUID())) let(her, ally, "§cA blow between you: the hand let go.");
    }

    /**
     * She's brought back (an ally held on long enough, or Zafkiel's Dalet hit her; by: who, null if nobody). She stays a Spirit:
     * worn out, her Reiryoku spent, and her crystal needs time before it can invert again.
     */
    public static void bringBack(ServerPlayer her, ServerPlayer by) {
        if (!inverted(her)) return;
        Qlipha.Rules r = DateALiveConfig.qliphaRules();
        clear(her);
        ReiryokuPool.set(her, 0);
        her.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200, 1));
        her.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1200, 0));
        her.setData(DateALiveMod.QLIPHA_AGAIN, her.level().getGameTime() + Qlipha.again(r));
        ServerLevel level = her.serverLevel();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, her.getX(), her.getY() + 1.0, her.getZ(), 60, 0.6, 1.0, 0.6, 0.4);
        level.playSound(null, her.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        String name = her.getName().getString(), them = GenderService.addressed(her).object;
        if (by != null) {
            her.sendSystemMessage(Component.literal("§d" + by.getName().getString() + " reached you. The Qlipha lets go: you're still a Spirit, but worn out."));
            by.sendSystemMessage(Component.literal("§dYou reached " + name + " and brought " + them + " back."));
            ModAdvancements.award(by, "reached_out");
            if (r.announce()) broadcast(her.getServer(), "§d[System] " + by.getName().getString() + " reached " + name + " and brought " + them + " back from despair!");
        } else {
            her.sendSystemMessage(Component.literal("§dTime turned back on your Qlipha: you're still a Spirit, but worn out."));
            if (r.announce()) broadcast(her.getServer(), "§d[System] " + name + " was brought back from despair!");
        }
    }

    // =================================================================================================================
    // THE REST
    // =================================================================================================================

    /** Her modifiers aren't saved: put them back as soon as she's here again. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && inverted(p)) {
            apply(p, meter(p), DateALiveConfig.qliphaRules());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        OFFERS.remove(id);
        HOLDS.remove(id);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        OFFERS.clear();
        HOLDS.clear();
    }

    static void broadcast(MinecraftServer server, String message) {
        if (server != null) server.getPlayerList().broadcastSystemMessage(Component.literal(message), false);
    }
}
