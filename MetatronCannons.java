package datealive;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Comparator;
import java.util.List;

/**
 * Metatron's floating cannons, and Satan's dark ones ({@link AngelEntity}s of a cannon kind): "Summon Cannons" / "Summon Dark
 * Cannons" calls six of them out, or sends them away. While they're out they cost Reiryoku each second and fly: they circle
 * you, and with Auto-Fire on ("Cannon Auto-Fire", on by default) they take turns darting out at the hostile mobs near you and
 * firing as they arrive. Her skills (Kadour, Artelif and Shemesh; Satan's Despair Ray and Extirpation) first gather them into an
 * arc behind your shoulders, and fire from there as they arrive ({@link #waitForCannons}). They fade when your Reiryoku runs out
 * or you stop being a spirit. SERVER side (the client only asks {@link #out}).
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class MetatronCannons {
    private MetatronCannons() {}

    /** A skill waiting for the cannons to gather (its name), and when they'll be there (game time): in the player's saved data. */
    static final String WAITING = "datealive_cannon_skill", WAITING_AT = "datealive_cannon_skill_at";

    /**
     * A skill that fires from the cannons ({@link Angels#cannonSkill}) waits for them: if they're out and not all gathered behind
     * you yet, they fly in, and the skill is cast as they arrive (true: don't cast it now). False: cast it now (no cannons out,
     * they're there already, or it's still recharging, which casting it says).
     */
    public static boolean waitForCannons(Player player, String ability) {
        Angels.Kind kind = Angels.cannonSkill(ability);
        if (kind == null || !(player.level() instanceof ServerLevel level)) return false;
        if (player.getPersistentData().contains(WAITING)) return true;           // one is waiting already: the cannons are on their way
        if (AbilityExecutor.coolingDown(player, ability)) return false;
        List<AngelEntity> cannons = AngelEntity.of(player, kind);
        if (cannons.isEmpty()) return false;
        long now = level.getGameTime();
        int wait = 0;
        for (AngelEntity c : cannons) {
            c.gather();
            wait = Math.max(wait, c.gatherWait(now));
        }
        if (wait <= 0) return false;
        player.getPersistentData().putString(WAITING, ability);
        player.getPersistentData().putLong(WAITING_AT, now + wait);
        return true;
    }

    /** The waiting skill is cast as the cannons arrive (if it's still one of yours; dropped if it has waited too long). */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !player.getPersistentData().contains(WAITING)) return;
        long now = player.level().getGameTime(), at = player.getPersistentData().getLong(WAITING_AT);
        if (now < at) return;
        String ability = player.getPersistentData().getString(WAITING);
        player.getPersistentData().remove(WAITING);
        player.getPersistentData().remove(WAITING_AT);
        if (player.isAlive() && now - at <= 20 && SpiritAbilities.isSpiritUser(player) && SpiritAbilities.getAvailableAbilities(player).contains(ability)) {
            AbilityExecutor.execute(player, ability);
        }
    }

    /** "Summon Cannons" (or Satan's "Summon Dark Cannons"): out, or away if they're out already. */
    public static void toggle(Player player, Angels.Kind kind) {
        if (!(player.level() instanceof ServerLevel level) || !kind.cannon()) return;
        String who = kind == Angels.Kind.DARK_CANNON ? "§5[Satan]" : "§e[Metatron]";
        if (out(player, kind)) {
            AngelEntity.dismiss(player, kind);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
            player.displayClientMessage(Component.literal(who + " Cannons dismissed."), true);
            return;
        }
        int power = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        boolean shido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int cost = Angels.cannonCost(power, shido);
        String skill = kind == Angels.Kind.DARK_CANNON ? "Summon Dark Cannons" : "Summon Cannons";
        if (!SpiritProgress.canPay(player, cost, skill)) return;
        SpiritProgress.pay(player, cost, skill);
        for (int i = 0; i < Angels.CANNONS; i++) AngelEntity.spawn(level, player, kind, i, Angels.CANNONS);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, kind == Angels.Kind.DARK_CANNON ? 0.7F : 1.6F);
        level.sendParticles(beam(kind), player.getX(), player.getY() + 2.0, player.getZ(), 30, 1.2, 0.6, 1.2, 0.05);
        player.displayClientMessage(Component.literal(who + " Cannons manifested." + (autoFire(player) ? " They'll fire on anything hostile near you." : " (Auto-Fire is off.)")), true);
    }

    /** "Summon Cannons" (Metatron's). */
    public static void toggle(Player player) {
        toggle(player, Angels.Kind.CANNON);
    }

    /** "Cannon Auto-Fire": whether the cannons shoot by themselves (they still fly, and her skills still fire from them). */
    public static void toggleAutoFire(Player player) {
        if (player.level().isClientSide()) return;
        boolean on = !autoFire(player);
        player.setData(DateALiveMod.CANNON_AUTO_FIRE, on);
        player.displayClientMessage(Component.literal(on ? "§e[Cannons] Auto-Fire on: they shoot hostile mobs by themselves."
                : "§7[Cannons] Auto-Fire off: they only fire with your skills."), true);
    }

    public static boolean autoFire(Player player) {
        return player.getData(DateALiveMod.CANNON_AUTO_FIRE);
    }

    /** Whether this spirit's cannons of this kind are out (either side: the ability wheel shows it). */
    public static boolean out(Player player, Angels.Kind kind) {
        return !AngelEntity.of(player, kind).isEmpty();
    }

    /** Whether Metatron's cannons are out. */
    public static boolean out(Player player) {
        return out(player, Angels.Kind.CANNON);
    }

    /** The light of a cannon's shot: white for Metatron's, dark violet for Satan's. */
    static ParticleOptions beam(Angels.Kind kind) {
        return kind == Angels.Kind.DARK_CANNON ? ParticleTypes.DRAGON_BREATH : ParticleTypes.END_ROD;
    }

    /**
     * Each cannon, every tick: the first takes the upkeep each second. A shot it set off on fires as it arrives. With Auto-Fire
     * on, each picks a target now and then (it turns to track it) and, on its turn, darts out at it.
     */
    static void tick(AngelEntity cannon, Player owner) {
        if (!(cannon.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        int power = owner.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        boolean shido = !owner.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        if (cannon.slot() == 0 && now % 20 == 0 && !owner.isCreative()) {
            int drain = Angels.cannonDrain(power, shido);
            if (!SpiritProgress.drain(owner, drain, cannon.kind() == Angels.Kind.DARK_CANNON ? "Summon Dark Cannons" : "Summon Cannons")) {
                AngelEntity.dismiss(owner, cannon.kind());
                owner.displayClientMessage(Component.literal("§c[Cannons] You ran out of Reiryoku! The cannons fade."), true);
                return;
            }
        }
        if (now == cannon.fireAt()) {
            // arriving: the shot, at the target if it's still there (else where it was)
            LivingEntity target = level.getEntity(cannon.targetId()) instanceof LivingEntity t && t.isAlive() && wanted(owner, t) ? t : null;
            fire(level, cannon, target != null ? eye(target) : cannon.dartPoint());
            if (target != null) target.hurt(level.damageSources().indirectMagic(cannon, owner), Angels.cannonDamage(power, shido));
        }
        if (!autoFire(owner)) {
            cannon.setTarget(-1);
            return;
        }
        if (Math.floorMod(now + cannon.slot(), 10) == 0) {
            List<LivingEntity> targets = targets(level, owner, cannon);
            int i = Angels.pick(cannon.slot(), targets.size());
            cannon.setTarget(i < 0 ? -1 : targets.get(i).getId());
        }
        if (Angels.fires(now, cannon.slot()) && cannon.canDart(now) && level.getEntity(cannon.targetId()) instanceof LivingEntity t && t.isAlive()
                && wanted(owner, t) && cannon.distanceTo(t) <= Angels.CANNON_RANGE + 4) {
            cannon.dartAt(eye(t), now);
            level.playSound(null, cannon.getX(), cannon.getY(), cannon.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.6F, 1.8F);
        }
    }

    /** The hostile things near her a cannon can see, nearest first. */
    static List<LivingEntity> targets(ServerLevel level, Player owner, AngelEntity cannon) {
        List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(Angels.CANNON_RANGE),
                t -> t.isAlive() && wanted(owner, t) && owner.distanceTo(t) <= Angels.CANNON_RANGE);
        found.removeIf(t -> !clear(level, cannon, muzzle(cannon, eye(t)), eye(t)));
        found.sort(Comparator.comparingDouble(owner::distanceToSqr));
        return found;
    }

    /**
     * What the cannons shoot by themselves: hostile mobs (but not a spirit you could still date), and anything that's attacking
     * you; never you, another player, or your own pets.
     */
    static boolean wanted(Player owner, LivingEntity t) {
        if (t == owner || t instanceof Player || t.isAlliedTo(owner)) return false;
        if (t instanceof TamableAnimal pet && pet.isOwnedBy(owner)) return false;
        if (t instanceof Mob m && m.getTarget() == owner) return true;
        return t instanceof Enemy && !(t instanceof SpiritEntity);
    }

    static Vec3 eye(LivingEntity t) {
        return t.position().add(0, t.getBbHeight() * 0.6, 0);
    }

    /** Where a cannon's muzzle is, pointed at {@code at}. */
    static Vec3 muzzle(AngelEntity cannon, Vec3 at) {
        Vec3 c = cannon.position();
        Vec3 d = at.subtract(c);
        double len = d.length();
        return len < 1e-6 ? c : c.add(d.scale(0.75 / len));
    }

    /** Nothing solid between the cannon and the point. */
    static boolean clear(ServerLevel level, AngelEntity cannon, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, cannon)).getType() == HitResult.Type.MISS;
    }

    /** One shot: the cannon kicks back, and a beam of light runs from its muzzle to the point. */
    static void fire(ServerLevel level, AngelEntity cannon, Vec3 at) {
        cannon.act("fire");
        Vec3 from = muzzle(cannon, at);
        Vec3 d = at.subtract(from);
        double len = d.length();
        int steps = (int) Math.min(60, Math.ceil(len / 0.6));
        ParticleOptions light = beam(cannon.kind());
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(d.scale(i / (double) Math.max(1, steps)));
            level.sendParticles(light, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.FLASH, from.x, from.y, from.z, 1, 0, 0, 0, 0);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7F, cannon.kind() == Angels.Kind.DARK_CANNON ? 0.9F : 1.9F);
    }

    /** Her cannons of this kind, gathered behind her for a skill (in slot order). */
    static List<AngelEntity> gathered(Player owner, Angels.Kind kind) {
        List<AngelEntity> cannons = AngelEntity.of(owner, kind);
        cannons.sort(Comparator.comparingInt(AngelEntity::slot));
        for (AngelEntity c : cannons) c.gather();
        return cannons;
    }

    /**
     * A skill fired from the cannons, if they're out: they gather behind her and each one shoots a beam at its point ({@code at},
     * taken in turn), and true. False if they aren't out (the skill fires from her as before).
     */
    public static boolean volley(Player owner, Angels.Kind kind, List<Vec3> at) {
        if (!(owner.level() instanceof ServerLevel level) || at.isEmpty()) return false;
        List<AngelEntity> cannons = gathered(owner, kind);
        if (cannons.isEmpty()) return false;
        for (int i = 0; i < cannons.size(); i++) {
            Vec3 p = at.get(i % at.size());
            cannons.get(i).aimAt(p, 12);
            fire(level, cannons.get(i), p);
        }
        return true;
    }

    /** Metatron's volley. */
    public static boolean volley(Player owner, List<Vec3> at) {
        return volley(owner, Angels.Kind.CANNON, at);
    }

    /** Where a beam starts for a skill aimed at {@code at}: the {@code i}-th cannon's muzzle (which gathers and fires), or your eyes. */
    public static Vec3 origin(Player owner, Angels.Kind kind, int i, Vec3 at) {
        if (!(owner.level() instanceof ServerLevel level)) return owner.getEyePosition();
        List<AngelEntity> cannons = gathered(owner, kind);
        if (cannons.isEmpty()) return owner.getEyePosition();
        AngelEntity c = cannons.get(Math.floorMod(i, cannons.size()));
        c.aimAt(at, 12);
        c.act("fire");
        level.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7F, 1.9F);
        return muzzle(c, at);
    }

    /** Metatron's. */
    public static Vec3 origin(Player owner, int i, Vec3 at) {
        return origin(owner, Angels.Kind.CANNON, i, at);
    }
}
