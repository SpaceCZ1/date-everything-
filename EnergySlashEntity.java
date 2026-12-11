package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Sandalphon's Energy Slash: a glowing cyan crescent ({@link EnergySlashRenderer}, shape in {@link SlashWave}). A normal one
 * stops at the first thing it hits. A charged one (held right-click, let go at full charge) is twice the size, flies straight
 * through creatures and the ground for {@link SlashWave#CHARGED_LIFETIME} ticks, hits every creature its crescent passes
 * through (each once, for half again as much), and cuts a trench along its way ([sandalphon] breakTerrain; never chests, machines or anything holding things).
 */
public class EnergySlashEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<Float> ROLL = SynchedEntityData.defineId(EnergySlashEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> CHARGED = SynchedEntityData.defineId(EnergySlashEntity.class, EntityDataSerializers.BOOLEAN);

    /** A charged slash hits harder. */
    static final float CHARGED_DAMAGE = 1.5F;
    /** A normal slash that flies this long without hitting anything is gone. */
    static final int MAX_LIFETIME = 100;

    /** The creatures a charged slash has already hit (each only once). */
    private final Set<UUID> struck = new HashSet<>();

    public EnergySlashEntity(EntityType<? extends ThrowableProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public EnergySlashEntity(Level level, LivingEntity shooter) {
        super(DateALiveMod.ENERGY_SLASH.get(), shooter, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ROLL, 0.0F);
        builder.define(CHARGED, false);
    }

    /** Charged or not, and how the crescent is turned about its way (degrees; 0 = level). */
    public void setStyle(boolean charged, float roll) {
        this.entityData.set(CHARGED, charged);
        this.entityData.set(ROLL, roll);
    }

    public boolean isCharged() {
        return this.entityData.get(CHARGED);
    }

    public float getRoll() {
        return this.entityData.get(ROLL);
    }

    /** A charged slash flies dead straight. */
    @Override
    protected double getDefaultGravity() {
        return isCharged() ? 0.0 : super.getDefaultGravity();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel serverLevel)) return;
        boolean charged = isCharged();
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY(), this.getZ(), charged ? 8 : 3, charged ? 1.2 : 0.5, 0.2, charged ? 1.2 : 0.5, 0.02);
        if (charged) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 4, 1.5, 0.4, 1.5, 0.02);
            Vec3 v = this.getDeltaMovement();
            if (v.length() > 1.0E-3) {
                // this tick's stretch of its way (a little more, so nothing is skipped between ticks)
                SlashWave.Frame frame = SlashWave.frame(new double[]{v.x, v.y, v.z}, getRoll());
                double depth = v.length() + 1.0;
                sweep(serverLevel, frame, depth);
                if (DateALiveConfig.sandalphonBreakTerrain()) cut(serverLevel, frame, depth);
            }
            if (this.tickCount >= SlashWave.CHARGED_LIFETIME) this.discard();
        } else if (this.tickCount >= MAX_LIFETIME) {
            this.discard();
        }
    }

    /** A charged slash hits every creature its whole crescent passes through (not only what's in its narrow middle). */
    private void sweep(ServerLevel level, SlashWave.Frame frame, double depth) {
        Entity owner = this.getOwner();
        double cx = this.getX(), cy = this.getY(), cz = this.getZ();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(SlashWave.reach(true, depth)))) {
            if (target == owner || !target.isAlive()) continue;
            double[] rel = {target.getX() - cx, target.getY() + target.getBbHeight() / 2 - cy, target.getZ() - cz};
            if (SlashWave.cuts(frame, true, rel, depth)) strike(target);
        }
    }

    /** Cuts the ground along this tick's stretch of its way. */
    private void cut(ServerLevel level, SlashWave.Frame frame, double depth) {
        double cx = this.getX(), cy = this.getY(), cz = this.getZ();
        BlockCarver.schedule(level, BlockPos.containing(cx, cy, cz), SlashWave.reach(true, depth), 1.0D, (pos, state, distSq, random) -> {
            if (!SlashWave.cuts(frame, true, new double[]{pos.getX() + 0.5 - cx, pos.getY() + 0.5 - cy, pos.getZ() + 0.5 - cz}, depth)) return null;
            if (!breakable(level, pos, state)) return null;
            if (random.nextInt(5) == 0) level.levelEvent(2001, pos, Block.getId(state));    // dust and a crack now and then
            return Blocks.AIR.defaultBlockState();
        });
    }

    /** Ground a slash may cut: not air, not unbreakable, nothing holding things (chests, machines, beds), not water or lava. */
    static boolean breakable(Level level, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getDestroySpeed(level, pos) >= 0 && !state.hasBlockEntity() && state.getFluidState().isEmpty();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        strike(result.getEntity());
        if (!isCharged()) this.discard();
    }

    /** The slash's blow on {@code target} (a charged slash hits each one only once). */
    private void strike(Entity target) {
        boolean charged = isCharged();
        if (charged && !struck.add(target.getUUID())) return;

        int multiplier = this.getPersistentData().getInt("power_multiplier");
        if (multiplier <= 0) multiplier = 4;
        boolean isShido = this.getPersistentData().getBoolean("is_shido");
        float damage = 3.75F * multiplier;
        if (isShido) damage *= 0.5F;                                           // 50% damage reduction for Shido
        if (charged) damage *= CHARGED_DAMAGE;

        target.hurt(this.damageSources().magic(), damage);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 1, 0, 0, 0, 0);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!isCharged()) this.discard();                                      // a charged slash flies on through
    }
}
