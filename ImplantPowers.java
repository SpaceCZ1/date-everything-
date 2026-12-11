package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The special Monocrystal implants (docs/34): the Oracle Jack's Neural Scan, the Vector Legs' Zero-G Dash and the Resonance Heart's
 * Overpulse, cast from the quick wheel like a Wizard's techniques (WizardTechniques sends them here); and the Phase Skin, which
 * turns a killing blow aside once in a while. Gamerule implantPowers turns all four off.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class ImplantPowers {
    private ImplantPowers() {}

    static final String COOLDOWN = "datealive_implant_", DASHED = "datealive_dashed_at", PHASED = "datealive_phased_at";

    static boolean on(Player p) {
        return p.level().getGameRules().getBoolean(DateALiveMod.IMPLANT_POWERS_RULE);
    }

    /** The powers her implants give her now (for the quick wheel). */
    public static List<String> available(Player p) {
        List<String> out = new ArrayList<>();
        for (Implants.Implant i : NeuralService.extra(p).powers()) out.add(i.power);
        return out;
    }

    public static int recharging(Player p, Implants.Implant i) {
        long left = p.getPersistentData().getLong(COOLDOWN + i.name()) - p.level().getGameTime();
        return left <= 0 ? 0 : (int) ((left + 19) / 20);
    }

    /** Why she can't use it now (null: she can). The Overpulse works even when she's overheated: that's what it's for. */
    public static String refusal(Player p, Implants.Implant i) {
        if (!on(p)) return "Implant powers are off in this world.";
        if (i == null || i.power == null || NeuralService.installed(p).get(i.slot) != i) return "You don't have that implant.";
        if (!NeuralService.eligible(p)) return "Only a licensed Wizard's implants answer.";
        if (NeuralService.blackedOut(p)) return "You've blacked out.";
        if (!NeuralService.online(p)) return "Your implants are offline.";
        if (i == Implants.Implant.RESONANCE_HEART && p.getData(DateALiveMod.SUIT_HEAT) <= 0) return "Nothing to vent.";
        int left = recharging(p, i);
        if (left > 0) return i.power + " is recharging (" + left + "s).";
        return null;
    }

    public static void cast(ServerPlayer p, Implants.Implant i) {
        String why = refusal(p, i);
        if (why != null) {
            p.displayClientMessage(Component.literal("§c" + why), true);
            return;
        }
        Implants.MonoRules r = DateALiveConfig.monoRules();
        ServerLevel level = p.serverLevel();
        switch (i) {
            case ORACLE_JACK -> scan(p, level, r);
            case VECTOR_LEGS -> dash(p, level, r);
            case RESONANCE_HEART -> overpulse(p, level, r);
            default -> { }
        }
        int recharge = NeuralService.effects(p).rechargePercent();              // a Cortex Overclock or Lattice Cortex speeds it too
        p.getPersistentData().putLong(COOLDOWN + i.name(), level.getGameTime() + r.powerRecharge(i) * 20L * (100 - recharge) / 100);
        NeuralService.raw(p, r.powerStrain(i));
    }

    // ================================================================================================================ Neural Scan
    /** Everything living around her glows for a while: how many. */
    static int scan(ServerPlayer p, ServerLevel level, Implants.MonoRules r) {
        double rad = Math.max(0, r.oracleRadius());
        Vec3 at = p.position();
        List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(rad),
                e -> e != p && e.isAlive() && e.position().distanceToSqr(at) <= rad * rad);
        for (LivingEntity e : found) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, Math.max(1, r.oracleSeconds()) * 20, 0, false, false));
        level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.7F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.7, p.getZ(), 20, 0.4, 0.2, 0.4, 0.05);
        p.displayClientMessage(Component.literal("§5Neural Scan: §7" + found.size() + (found.size() == 1 ? " signal" : " signals") + " within " + (int) rad + " blocks."), true);
        return found.size();
    }

    // ================================================================================================================ Zero-G Dash
    static void dash(ServerPlayer p, ServerLevel level, Implants.MonoRules r) {
        Vec3 v = p.getLookAngle().normalize().scale(Implants.dashSpeed(r.vectorDistance()));
        p.setDeltaMovement(v);
        p.hurtMarked = true;                                                     // the game sends her the new speed
        p.fallDistance = 0;
        p.getPersistentData().putLong(DASHED, level.getGameTime());
        level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.5, p.getZ(), 12, 0.2, 0.2, 0.2, 0.05);
        level.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    /** For 3 seconds after a dash, a fall doesn't hurt her. */
    static boolean dashing(Player p) {
        long at = p.getPersistentData().getLong(DASHED);
        return at > 0 && p.level().getGameTime() - at <= 60;
    }

    // ================================================================================================================ Overpulse
    static void overpulse(ServerPlayer p, ServerLevel level, Implants.MonoRules r) {
        int heat = p.getData(DateALiveMod.SUIT_HEAT);
        p.setData(DateALiveMod.SUIT_HEAT, 0);
        p.setData(DateALiveMod.SUIT_LOCKED, false);
        int strain = Implants.overpulseStrain(heat, r);
        NeuralService.raw(p, strain);
        level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.6, 0.6, 0.6, 0.15);
        level.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.2F, 0.5F);
        p.displayClientMessage(Component.literal("§bOverpulse: §7all heat vented. §d+" + Implants.pc(strain) + "% strain"), true);
    }

    // ================================================================================================================ hits
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && dashing(p) && event.getSource().is(DamageTypeTags.IS_FALL)) event.setCanceled(true);
    }

    /** The Phase Skin: a killing blow (not the void, not /kill) leaves her at one heart, untouchable a moment; once every so often. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !on(p) || !NeuralService.extra(p).phase()) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Implants.MonoRules r = DateALiveConfig.monoRules();
        long now = p.level().getGameTime();
        if (!Implants.phaseReady(now, p.getPersistentData().getLong(PHASED), r)) return;
        event.setCanceled(true);
        p.setHealth(2.0F);
        p.getPersistentData().putLong(PHASED, now);
        p.getPersistentData().putLong(CorePowers.UNTOUCHABLE, now + Math.max(0, r.phaseUntouchableTicks()));
        NeuralService.raw(p, r.phaseStrain());
        if (p.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
        p.displayClientMessage(Component.literal("§dPhase Skin: §7the blow passes through you."), true);
        ModAdvancements.award(p, "phase_saved");
    }
}
