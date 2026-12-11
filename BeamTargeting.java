package datealive;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Who does a beam or a bullet really hit?
 *
 * FIX: the abilities and guns used a "cone" test (the angle to the target had to be small enough). A cone gets wider
 * the further it goes - up to 19 blocks to each side for a gun - it ignored walls, and the guns hit whoever was FIRST in
 * a list instead of the nearest. Now a beam is a straight line with a fixed width, solid blocks stop it, and bullets
 * hit the nearest target on the line.
 */
public final class BeamTargeting {
    private BeamTargeting() {}

    /** Distance from the origin to where the line enters the (widened) hitbox, or -1 if the line misses it. */
    private static double distanceToHit(Vec3 origin, Vec3 dir, Entity target, double radius) {
        AABB box = target.getBoundingBox().inflate(radius);
        if (box.contains(origin)) return 0.0D;
        Optional<Vec3> hit = box.clip(origin, origin.add(dir.scale(200.0D)));
        return hit.isPresent() ? origin.distanceTo(hit.get()) : -1.0D;
    }

    /**
     * Is this target on the line of fire (within "radius" blocks of it) with no solid block in between?
     * The range is limited by the caller (it only offers targets that are inside its own search box).
     */
    public static boolean isHit(LivingEntity shooter, Vec3 dir, Entity target, double radius) {
        if (target == shooter) return false;
        Vec3 origin = shooter.getEyePosition();
        if (distanceToHit(origin, dir, target, radius) < 0.0D) return false;

        // A solid block between the shooter and the target stops the beam
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        BlockHitResult wall = shooter.level().clip(new ClipContext(origin, targetCenter, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        return wall.getType() == HitResult.Type.MISS;
    }

    /** The NEAREST living thing on the line of fire within "range" blocks, or null. Used by bullets. */
    public static LivingEntity findFirst(LivingEntity shooter, Vec3 dir, double range, double radius) {
        Vec3 origin = shooter.getEyePosition();
        AABB search = new AABB(origin, origin.add(dir.scale(range))).inflate(radius + 1.0D);

        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : shooter.level().getEntitiesOfClass(LivingEntity.class, search)) {
            if (!isHit(shooter, dir, candidate, radius)) continue;
            double distance = distanceToHit(origin, dir, candidate, radius);
            if (distance <= range && distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }
}
