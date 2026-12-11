package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class AstLaserEntity extends ThrowableProjectile {
    /** What a hit does (the weapon that fired it sets it: a Wizard's overclock and Firepower raise it). */
    public float damage = 6.0F;
    /** The heavy blaster's shots burst where they hit (a blast that breaks no blocks); 0 for the others. */
    public float blast = 0.0F;
    /** How many more it goes through after a hit (a Prototype lance: 3); 0: the first hit stops it. */
    public int pierce = 0;
    private final java.util.Set<Integer> hit = new java.util.HashSet<>();

    public AstLaserEntity(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    public AstLaserEntity(Level level, LivingEntity shooter) {
        super(DateALiveMod.AST_LASER.get(), shooter, level);
        this.setNoGravity(true); // Lasers shoot in a perfectly straight line!
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel serverLevel) {
            // Draws a bright cyan glowing line as it flies
            serverLevel.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 2, 0.0, 0.0, 0.0, 0.0);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        }
        // Despawn after 100 ticks (5 seconds) so they don't fly infinitely into the void
        if (this.tickCount > 100) this.discard();
    }

    /** Never the same one twice (a piercing shot), and a Bandersnatch's shots go through the others of its kind. */
    @Override
    protected boolean canHitEntity(net.minecraft.world.entity.Entity target) {
        if (hit.contains(target.getId())) return false;
        if (DemUnits.isDem(this.getOwner()) && DemUnits.isDem(target)) return false;     // DEM's shots go through DEM's units
        return super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        hit.add(result.getEntity().getId());
        result.getEntity().hurt(this.damageSources().indirectMagic(this, this.getOwner()), this.damage);
        burst();
        if (this.pierce > 0) {
            this.pierce--;                                               // a lance: on through the next one
            return;
        }
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        burst();
        this.discard();
    }

    private void burst() {
        if (this.blast > 0 && !this.level().isClientSide()) {
            this.level().explode(this.getOwner(), this.getX(), this.getY(), this.getZ(), this.blast, Level.ExplosionInteraction.NONE);
        }
    }
}