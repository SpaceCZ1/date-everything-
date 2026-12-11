package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class AstMissileEntity extends ThrowableProjectile {
    /** Its explosion's power (the launcher sets it: a Wizard's overclock and Firepower raise it a little). */
    public float power = 2.5F;

    public AstMissileEntity(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    public AstMissileEntity(Level level, LivingEntity shooter) {
        super(DateALiveMod.AST_MISSILE.get(), shooter, level);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel serverLevel) {
            // Emits a heavy smoke and fire trail like a rocket
            serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY(), this.getZ(), 3, 0.1, 0.1, 0.1, 0.0);
            serverLevel.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
        }
        if (this.tickCount > 200) this.discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        explode();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        explode();
    }

    private void explode() {
        if (!this.level().isClientSide()) {
            // Creates a size 2.5 explosion (Slightly smaller than TNT)
            this.level().explode(this.getOwner(), this.getX(), this.getY(), this.getZ(), this.power, Level.ExplosionInteraction.NONE);
            this.discard();
        }
    }
}