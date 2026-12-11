package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * The Realizer Cores' powers (docs/33), cast from the quick wheel like a Wizard's techniques (WizardTechniques sends them
 * here) and paid for in the suit's heat: the Monocrystal Lance (a piercing beam), the Aegis Dome (a dome that stops what's
 * shot into it by anything but players and pushes enemies out), the Phantom Blink (a short blink, untouchable for a moment) and
 * the Graviton Well (pulls things together, then slams them). Server side; the numbers are CustomSuit.PowerRules.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class CorePowers {
    private CorePowers() {}

    static final String COOLDOWN = "datealive_core_", UNTOUCHABLE = "datealive_phantom_until";

    /** An Aegis Dome: where, whose, until when. */
    record Dome(ResourceKey<Level> level, Vec3 at, UUID owner, long until, double radius) {}

    /** A Graviton Well: where, whose, when it slams, how far it reaches, the slam's damage. */
    record Well(ResourceKey<Level> level, Vec3 at, UUID owner, long slam, double radius, float damage) {}

    static final List<Dome> DOMES = new ArrayList<>();
    static final List<Well> WELLS = new ArrayList<>();

    static boolean on(Level l) {
        return l.getGameRules().getBoolean(DateALiveMod.CORE_POWERS_RULE);
    }

    /** Seconds before it can be used again (0: now). */
    public static int recharging(Player p, CustomSuit.Core c) {
        long left = p.getPersistentData().getLong(COOLDOWN + c.name()) - p.level().getGameTime();
        return left <= 0 ? 0 : (int) ((left + 19) / 20);
    }

    /** Why she can't use it now (null: she can). */
    public static String refusal(Player p, CustomSuit.Core c) {
        if (!on(p.level())) return "Realizer Core powers are off in this world.";
        if (!WizardProgress.isWizard(p)) return "Only a licensed Wizard can run a Realizer Core.";
        CustomSuit.Design d = CustomCrUnitItem.suit(p);
        if (d == null || d.core() != c) return "Put on a custom Wiring Suit with a " + c.title + " Core.";
        if (NeuralService.blackedOut(p)) return "You've blacked out.";
        if (WizardSuit.locked(p)) return "Overheated! Only Emergency Vent works until it cools.";
        int left = recharging(p, c);
        if (left > 0) return c.power + " is recharging (" + left + "s).";
        return null;
    }

    public static void cast(ServerPlayer p, CustomSuit.Core c) {
        String why = refusal(p, c);
        if (why != null) {
            p.displayClientMessage(Component.literal("§c" + why), true);
            return;
        }
        CustomSuit.PowerRules r = DateALiveConfig.powerRules();
        int[] n = r.of(c);
        ServerLevel level = p.serverLevel();
        switch (c) {
            case LANCE -> lance(p, level, n);
            case AEGIS -> aegis(p, level, n);
            case PHANTOM -> phantom(p, level, n);
            case GRAVITON -> graviton(p, level, n);
        }
        int recharge = NeuralService.effects(p).rechargePercent();             // a Cortex Overclock recharges it faster too
        p.getPersistentData().putLong(COOLDOWN + c.name(), level.getGameTime() + r.recharge(c) * 20L * (100 - recharge) / 100);
        WizardSuit.addHeat(p, r.heat(c) * Wizards.UNIT);
        NeuralService.technique(p);
        WizardProgress.giveXp(p, WizardProgress.rules(p).leveling().xpPerTechnique());
        ModAdvancements.award(p, "core_power");
    }

    // ================================================================================================================ the Lance
    /** Living things the line from {@code from} to {@code to} passes through, nearest first, at most {@code most}. */
    static List<LivingEntity> along(Level level, Entity caster, Vec3 from, Vec3 to, int most) {
        AABB box = new AABB(from, to).inflate(1.0);
        List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != caster && e.isAlive() && !e.isSpectator() && e.getBoundingBox().inflate(0.3).clip(from, to).isPresent());
        hit.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
        return hit.size() > most ? new ArrayList<>(hit.subList(0, Math.max(0, most))) : hit;
    }

    static void lance(ServerPlayer p, ServerLevel level, int[] n) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(n[3]));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 stop = block.getType() == BlockHitResult.Type.MISS ? end : block.getLocation();
        List<LivingEntity> hit = along(level, p, eye, stop, n[4]);
        Wizards.Rules wr = WizardProgress.rules(p);                  // her Firepower, Overclock and the rest raise it as they raise a sniper shot
        float scale = WizardSuit.weaponDamage(p, Wizards.Weapon.SNIPER, wr) / Math.max(0.1F, wr.weapons().damage()[Wizards.Weapon.SNIPER.ordinal()] / 10.0F);
        for (LivingEntity e : hit) e.hurt(p.damageSources().indirectMagic(p, p), n[2] * scale);
        double len = stop.distanceTo(eye);
        Vec3 dir = p.getLookAngle();
        for (double t = 1.0; t < len; t += 0.6) level.sendParticles(ParticleTypes.END_ROD, eye.x + dir.x * t, eye.y + dir.y * t - 0.15, eye.z + dir.z * t, 1, 0.02, 0.02, 0.02, 0.0);
        level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 1.6F);
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 2.0F);
        p.displayClientMessage(Component.literal("§dMonocrystal Lance: " + hit.size() + (hit.size() == 1 ? " hit." : " hits.")), true);
    }

    // ================================================================================================================ the Aegis
    static void aegis(ServerPlayer p, ServerLevel level, int[] n) {
        DOMES.add(new Dome(level.dimension(), p.position(), p.getUUID(), level.getGameTime() + n[2] * 20L, n[3]));
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.3F);
        ring(level, p.position(), n[3]);
        p.displayClientMessage(Component.literal("§bAegis Dome: " + n[2] + "s."), true);
    }

    static void ring(ServerLevel level, Vec3 at, double radius) {
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32;
            level.sendParticles(ParticleTypes.END_ROD, at.x + Math.cos(a) * radius, at.y + 0.2, at.z + Math.sin(a) * radius, 1, 0, 0.3, 0, 0.0);
        }
    }

    /** What a dome stops: anything shot by something that isn't a player. */
    static boolean blocked(Projectile shot) {
        return !(shot.getOwner() instanceof Player);
    }

    // ================================================================================================================ the Phantom
    /** Where a blink of {@code distance} along her look takes her: as far as she fits, in half-block steps. */
    static Vec3 blink(Player p, double distance) {
        Vec3 dir = p.getLookAngle(), best = p.position();
        for (double t = 0.5; t <= distance; t += 0.5) {
            Vec3 to = p.position().add(dir.scale(t));
            AABB box = p.getBoundingBox().move(to.subtract(p.position()));
            if (!p.level().noCollision(p, box)) break;
            best = to;
        }
        return best;
    }

    static void phantom(ServerPlayer p, ServerLevel level, int[] n) {
        Vec3 from = p.position(), to = blink(p, n[2]);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1, from.z, 30, 0.3, 0.6, 0.3, 0.05);
        p.teleportTo(to.x, to.y, to.z);
        p.fallDistance = 0;
        p.getPersistentData().putLong(UNTOUCHABLE, level.getGameTime() + n[3]);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 1, to.z, 30, 0.3, 0.6, 0.3, 0.05);
        level.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.5F);
    }

    public static boolean untouchable(Player p) {
        return p.getPersistentData().getLong(UNTOUCHABLE) > p.level().getGameTime();
    }

    // ================================================================================================================ the Graviton
    static void graviton(ServerPlayer p, ServerLevel level, int[] n) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(n[2]));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 at = block.getType() == BlockHitResult.Type.MISS ? end : block.getLocation().add(0, 1.0, 0);
        WELLS.add(new Well(level.dimension(), at, p.getUUID(), level.getGameTime() + n[4] * 20L, n[3], n[5]));
        level.sendParticles(ParticleTypes.PORTAL, at.x, at.y, at.z, 60, 0.8, 0.8, 0.8, 0.6);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.2F, 0.6F);
    }

    /** What a well pulls: the living, but not players or their pets. */
    static boolean pulled(LivingEntity e) {
        return e.isAlive() && !(e instanceof Player) && !(e instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    // ================================================================================================================ each tick
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tick(event.getServer());
    }

    static void tick(MinecraftServer server) {
        for (Iterator<Dome> it = DOMES.iterator(); it.hasNext(); ) {
            Dome d = it.next();
            ServerLevel level = server.getLevel(d.level());
            if (level == null || level.getGameTime() >= d.until()) {
                it.remove();
                continue;
            }
            AABB box = new AABB(d.at(), d.at()).inflate(d.radius());
            double r2 = d.radius() * d.radius();
            for (Projectile shot : level.getEntitiesOfClass(Projectile.class, box, s -> s.position().distanceToSqr(d.at()) <= r2 && blocked(s))) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, shot.getX(), shot.getY(), shot.getZ(), 6, 0.1, 0.1, 0.1, 0.05);
                shot.discard();
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e instanceof Enemy && e.isAlive() && e.position().distanceToSqr(d.at()) <= r2)) {
                double[] push = CustomSuit.push(e.getX() - d.at().x, e.getZ() - d.at().z);
                e.setDeltaMovement(push[0], Math.max(0.1, e.getDeltaMovement().y), push[1]);
                e.hurtMarked = true;
            }
            if (level.getGameTime() % 10 == 0) ring(level, d.at(), d.radius());
        }
        for (Iterator<Well> it = WELLS.iterator(); it.hasNext(); ) {
            Well w = it.next();
            ServerLevel level = server.getLevel(w.level());
            if (level == null) {
                it.remove();
                continue;
            }
            AABB box = new AABB(w.at(), w.at()).inflate(w.radius());
            double r2 = w.radius() * w.radius();
            List<LivingEntity> in = level.getEntitiesOfClass(LivingEntity.class, box, e -> pulled(e) && e.position().distanceToSqr(w.at()) <= r2);
            if (level.getGameTime() >= w.slam()) {
                Entity owner = level.getEntity(w.owner());
                for (LivingEntity e : in) {
                    e.hurt(owner instanceof Player op ? op.damageSources().indirectMagic(op, op) : level.damageSources().magic(), w.damage());
                    e.setDeltaMovement(0, -1.2, 0);
                    e.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.EXPLOSION, w.at().x, w.at().y, w.at().z, 3, 0.8, 0.4, 0.8, 0.0);
                level.playSound(null, w.at().x, w.at().y, w.at().z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 0.7F);
                it.remove();
                continue;
            }
            for (LivingEntity e : in) {
                double[] v = CustomSuit.pull(e.getX() - w.at().x, e.getY() - w.at().y, e.getZ() - w.at().z, w.radius());
                e.setDeltaMovement(v[0], v[1], v[2]);
                e.hurtMarked = true;
                e.fallDistance = 0;
            }
            if (level.getGameTime() % 4 == 0) level.sendParticles(ParticleTypes.PORTAL, w.at().x, w.at().y, w.at().z, 12, 0.5, 0.5, 0.5, 0.8);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player p && untouchable(p) && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DOMES.clear();
        WELLS.clear();
    }
}
