package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A Wizard's techniques: learned in the Wizard Tree, bound to the cast keys from the quick wheel like a spirit's skills, and
 * paid for in heat instead of Reiryoku. Each needs a module of its kind running (Emergency Vent needs none, and is the one
 * that works while the suit is locked out). Server side; the rules are Wizards.Techniques.
 */
public final class WizardTechniques {
    private WizardTechniques() {}

    static final String COOLDOWN = "datealive_technique_";

    /** What the quick wheel shows a Wizard: the techniques she knows, and her custom suit's Realizer Core power (docs/33). */
    public static List<String> available(Player p) {
        List<String> out = Wizards.titles(WizardProgress.known(p));
        CustomSuit.Design custom = CustomCrUnitItem.suit(p);
        List<String> implants = ImplantPowers.available(p);                    // her special implants' powers (docs/34)
        if (custom == null && implants.isEmpty()) return out;
        List<String> with = new java.util.ArrayList<>(out);
        if (custom != null) with.add(custom.core().power);
        with.addAll(implants);
        return with;
    }

    /** Seconds before it can be used again (0: now). */
    public static int recharging(Player p, Wizards.Technique t) {
        long left = p.getPersistentData().getLong(COOLDOWN + t.name()) - p.level().getGameTime();
        return left <= 0 ? 0 : (int) ((left + 19) / 20);
    }

    /** Why she can't use it now (null: she can). */
    public static String refusal(Player p, Wizards.Technique t) {
        if (t == null || !WizardProgress.isWizard(p) || !WizardProgress.knows(p, t)) return "You don't know that technique.";
        if (WizardSuit.suit(p).isEmpty()) return "Put on a CR-Unit Wiring Suit first.";
        if (NeuralService.blackedOut(p)) return "You've blacked out.";
        if (t != Wizards.Technique.VENT && WizardSuit.locked(p)) return "Overheated! Only Emergency Vent works until it cools.";
        if (t.needs != null && WizardSuit.online(p, t.needs) == 0) {
            int offline = WizardSuit.offline(p);
            if (offline > 0) return "Your modules are offline for " + (offline + 19) / 20 + "s.";
            if (WizardSuit.overloaded(p)) return "Your loadout is over your bandwidth: nothing runs.";
            return t.title + " needs " + t.needs.title + " in your Wiring Suit.";
        }
        int left = recharging(p, t);
        if (left > 0) return t.title + " is recharging (" + left + "s).";
        return null;
    }

    /** Uses it (from the cast keys). */
    public static void cast(ServerPlayer p, String name) {
        CustomSuit.Core core = CustomSuit.Core.ofPower(name);
        if (core != null) {                                                  // a Realizer Core's power
            CorePowers.cast(p, core);
            return;
        }
        Implants.Implant implant = Implants.Implant.ofPower(name);
        if (implant != null) {                                               // a special implant's power
            ImplantPowers.cast(p, implant);
            return;
        }
        Wizards.Technique t = Wizards.Technique.of(name);
        String why = refusal(p, t);
        if (why != null) {
            p.displayClientMessage(Component.literal("§c" + why), true);
            return;
        }
        Wizards.Rules r = WizardProgress.rules(p);
        Wizards.Techniques tr = r.techniques();
        ServerLevel level = p.serverLevel();
        switch (t) {
            case VENT -> vent(p, r, level);
            case BURST -> {
                Vec3 look = p.getLookAngle();
                p.setDeltaMovement(look.scale(tr.burstPower() / 10.0).add(0, 0.15, 0));
                p.hurtMarked = true;
                p.fallDistance = 0;
                level.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 0.3, p.getZ(), 20, 0.2, 0.1, 0.2, 0.05);
                level.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, 1.2F);
            }
            case PULSE -> {
                List<LivingEntity> found = around(p, tr.pulseRadius());
                for (LivingEntity e : found) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, tr.pulseSeconds() * 20, 0, false, false));
                level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 60, 3.0, 1.0, 3.0, 0.2);
                level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.8F);
                p.displayClientMessage(Component.literal("§bScanner Pulse: " + found.size() + (found.size() == 1 ? " signature" : " signatures") + " lit up."), true);
            }
            case BIND -> {
                List<LivingEntity> held = around(p, tr.bindRadius());
                for (LivingEntity e : held) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, tr.bindSeconds() * 20, 4, false, true));
                    e.setDeltaMovement(Vec3.ZERO);
                    e.hurtMarked = true;
                    if (e instanceof Mob m) m.getNavigation().stop();
                    level.sendParticles(ParticleTypes.ENCHANT, e.getX(), e.getY() + 1.0, e.getZ(), 15, 0.4, 0.6, 0.4, 0.1);
                }
                level.playSound(null, p.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.0F, 1.5F);
                p.displayClientMessage(Component.literal("§bTerritory Bind: " + held.size() + " held."), true);
            }
            case OVERDRIVE -> {
                p.setData(DateALiveMod.OVERDRIVE, level.getGameTime() + tr.overdriveSeconds() * 20L);
                level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 0.7F);
                p.displayClientMessage(Component.literal("§6Overdrive! §7" + tr.overdriveSeconds() + "s of cool weapons and +" + tr.overdriveDamage()
                        + "% damage. Your suit pays for it after."), true);
            }
            case CRUSH -> {
                List<LivingEntity> hit = around(p, tr.crushRadius());
                for (LivingEntity e : hit) {
                    e.hurt(p.damageSources().indirectMagic(p, p), tr.crushDamage());
                    Vec3 away = e.position().subtract(p.position());
                    double len = Math.max(0.3, away.length());
                    e.push(away.x / len * 1.2, 0.5, away.z / len * 1.2);
                    e.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 0.5, p.getZ(), 4, 1.5, 0.3, 1.5, 0.0);
                level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.3F);
            }
        }
        int recharge = NeuralService.effects(p).rechargePercent();             // a Cortex Overclock recharges them faster
        p.getPersistentData().putLong(COOLDOWN + t.name(), level.getGameTime() + tr.cooldown(t) * 20L * (100 - recharge) / 100);
        WizardSuit.addHeat(p, tr.heat(t) * Wizards.UNIT);
        NeuralService.technique(p);
        WizardProgress.giveXp(p, r.leveling().xpPerTechnique());
    }

    /** Emergency Vent: dumps a share of the suit's (and her weapons') top heat; the modules are off while it vents. */
    static void vent(ServerPlayer p, Wizards.Rules r, ServerLevel level) {
        Wizards.Techniques tr = r.techniques();
        int max = WizardSuit.maxHeat(p);
        int h = Math.max(0, p.getData(DateALiveMod.SUIT_HEAT) - (int) ((long) max * tr.ventPercent() / 100));
        p.setData(DateALiveMod.SUIT_HEAT, h);
        p.setData(DateALiveMod.SUIT_OFFLINE, Math.max(WizardSuit.offline(p), tr.ventSeconds() * 20));
        long now = level.getGameTime();
        for (ItemStack held : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
            Wizards.Weapon w = weapon(held);
            if (w == null) continue;
            int cool = WizardSuit.gunCool(held, w, r);
            WizardSuit.setGun(held, WizardSuit.gun(held).vent(now, cool, Wizards.weaponMax(), tr.ventPercent()), cool);
        }
        WizardSuit.applyFlight(p, 0, r);
        level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.4, 0.6, 0.4, 0.08);
        level.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.0F);
        p.displayClientMessage(Component.literal("§bEmergency Vent: §7heat dumped, modules off for " + tr.ventSeconds() + "s."), true);
    }

    static Wizards.Weapon weapon(ItemStack s) {
        if (s.getItem() instanceof AstWeaponItem gun) return gun.weapon();
        if (s.getItem() instanceof LaserBladeItem) return Wizards.Weapon.BLADE;
        return null;
    }

    /** Living things within reach of her, but not her. */
    static List<LivingEntity> around(Player p, double radius) {
        AABB box = p.getBoundingBox().inflate(radius);
        return p.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive() && e.distanceToSqr(p) <= radius * radius);
    }
}
