package datealive;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.joml.Vector3f;

import java.util.EnumSet;

/**
 * What one AST squad member does each tick: fly to its place in the ring around the target, and fire when allowed, with a
 * warning first (a red aiming line for snipers, a lock-on tone and then a volley of three for bombardiers). The Vanguard
 * closes in and strikes with its blade. AstSquadService decides the target and the place.
 * Runs before the soldier's own attack goals, so a squad member never fights on its own.
 */
public class AstSquadGoal extends Goal {
    private static final DustParticleOptions AIM = new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 0.7F);

    private final AstSoldierEntity mob;
    private int cooldown;
    private int volley, volleyDelay;
    private boolean charged, warned;

    public AstSquadGoal(AstSoldierEntity mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return AstSquadService.orderFor(mob) != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        AstSquadPlan.Role role = AstSquadService.roleOf(mob);
        cooldown = role.fireTicks / 2 + mob.getRandom().nextInt(Math.max(1, role.fireTicks / 2)) + role.warningTicks;
        volley = 0;
        charged = false;
        warned = false;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        AstSquadService.Order order = AstSquadService.orderFor(mob);
        if (order == null) return;
        LivingEntity target = order.target();
        if (target != mob.getTarget()) mob.setTarget(target);

        double[] go = order.goTo();
        if (go != null) {
            if (target != null || order.fleeing()) mob.getMoveControl().setWantedPosition(go[0], go[1], go[2], order.fleeing() ? 1.6 : 1.2);
            else if (mob.tickCount % 20 == 0 && mob.distanceToSqr(go[0], go[1], go[2]) > 4) {
                mob.getNavigation().moveTo(go[0], go[1], go[2], 1.0);      // guards walk around their camp (a new path once a second)
            }
        }
        if (target == null) return;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (order.regrouping() || order.fleeing()) return;

        AstSquadPlan.Role role = order.role();
        if (role == AstSquadPlan.Role.VANGUARD) {
            if (!charged) {
                AstSquadService.say(mob, AstSquadPlan.Call.CHARGE);
                charged = true;
            }
            if (cooldown > 0) cooldown--;
            double reach = 2.5 + target.getBbWidth() / 2;
            if (cooldown <= 0 && mob.distanceToSqr(target) <= reach * reach) {
                mob.swing(InteractionHand.MAIN_HAND);
                mob.doHurtTarget(target);
                cooldown = role.fireTicks;
            }
            return;
        }

        if (volley > 0) {                                     // the rest of a missile volley
            if (--volleyDelay <= 0) {
                mob.performRangedAttack(target, 1.0F);
                volley--;
                volleyDelay = 5;
            }
            return;
        }

        cooldown--;
        if (cooldown == role.warningTicks && mob.hasLineOfSight(target)) warn(target, role);
        if (cooldown > 0) return;
        if (!warned) {                                       // never a shot without its warning
            cooldown = role.warningTicks + 1;
            return;
        }
        if (!order.mayFire() || !mob.hasLineOfSight(target)) {
            cooldown = role.warningTicks + 10;                // not now: try again, with a fresh warning
            warned = false;
            return;
        }
        mob.performRangedAttack(target, 1.0F);
        warned = false;
        if (role == AstSquadPlan.Role.BOMBARDIER) {
            AstSquadService.say(mob, AstSquadPlan.Call.MISSILES);
            volley = 2;
            volleyDelay = 5;
        }
        cooldown = role.fireTicks;
    }

    /** The fair warning: you can see a shot coming. */
    private void warn(LivingEntity target, AstSquadPlan.Role role) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        warned = true;
        if (role == AstSquadPlan.Role.BOMBARDIER) {
            level.playSound(null, target.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.HOSTILE, 1.5F, 2.0F);
            return;
        }
        double sx = mob.getX(), sy = mob.getEyeY(), sz = mob.getZ();
        double tx = target.getX(), ty = target.getY() + target.getBbHeight() * 0.6, tz = target.getZ();
        double dist = Math.sqrt((tx - sx) * (tx - sx) + (ty - sy) * (ty - sy) + (tz - sz) * (tz - sz));
        int steps = (int) Math.min(64, dist / 0.75);
        for (int i = 1; i <= steps; i++) {
            double f = i / (double) steps;
            level.sendParticles(AIM, sx + (tx - sx) * f, sy + (ty - sy) * f, sz + (tz - sz) * f, 1, 0, 0, 0, 0);
        }
        level.playSound(null, mob.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.6F, 2.0F);
        if (mob.getRandom().nextInt(3) == 0) AstSquadService.say(mob, AstSquadPlan.Call.AIM);
    }
}
