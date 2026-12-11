package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A DEM drop pod: it falls from the sky with a trail of fire, hits the ground hard (it hurts whoever it lands on, and breaks no
 * blocks), opens its doors and lets out the Bandersnatch it carries. Then it smokes for a while and is gone.
 */
public class DemDropPodEntity extends Entity implements GeoEntity {
    static final EntityDataAccessor<Integer> LANDED = SynchedEntityData.defineId(DemDropPodEntity.class, EntityDataSerializers.INT);
    /** Ticks from landing to the doors opening, and to the pod being gone. */
    public static final int OPEN_TICKS = 20, GONE_TICKS = 200;
    public static final double FALL_SPEED = 1.4;

    private UUID raid;
    private int load = 3;
    private BlockPos rally;
    private boolean released;
    private AnimatableInstanceCache cache;

    public DemDropPodEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    /** Whose raid it's for, how many Bandersnatch it carries, and where they go. */
    public void setup(UUID raid, int load, BlockPos rally) {
        this.raid = raid;
        this.load = Math.max(0, load);
        this.rally = rally == null ? null : rally.immutable();
    }

    public UUID raid() { return raid; }
    public int load() { return load; }
    public boolean released() { return released; }

    /** The tick it landed (-1: still falling). */
    public int landedAt() {
        return this.entityData.get(LANDED);
    }

    public boolean landed() {
        return landedAt() >= 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LANDED, -1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!landed()) {
            this.setDeltaMovement(0, -FALL_SPEED, 0);
            this.move(MoverType.SELF, this.getDeltaMovement());
            if (this.level().isClientSide()) {
                for (int i = 0; i < 3; i++) {
                    this.level().addParticle(ParticleTypes.FLAME, this.getX() + (this.random.nextDouble() - 0.5) * 0.8, this.getY() + 2.6,
                            this.getZ() + (this.random.nextDouble() - 0.5) * 0.8, 0, 0.2, 0);
                }
                this.level().addParticle(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 3.0, this.getZ(), 0, 0.1, 0);
            } else if (this.onGround() || this.verticalCollision || this.tickCount > 600 || this.getY() < this.level().getMinBuildHeight()) {
                land();
            }
            return;
        }
        int since = this.tickCount - landedAt();
        if (this.level().isClientSide()) {
            if (this.random.nextInt(3) == 0) this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 2.2, this.getZ(), 0, 0.05, 0);
            return;
        }
        if (!released && since >= OPEN_TICKS) release();
        if (since >= GONE_TICKS) {
            if (this.level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.2, this.getZ(), 20, 0.6, 0.8, 0.6, 0.05);
            this.discard();
        }
    }

    /** It's down: the impact (whoever is under it is hurt and thrown), the dust, the sound. */
    void land() {
        if (landed()) return;
        this.entityData.set(LANDED, this.tickCount);
        this.setDeltaMovement(Vec3.ZERO);
        if (!(this.level() instanceof ServerLevel sl)) return;
        sl.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.5, this.getZ(), 3, 0.8, 0.3, 0.8, 0);
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.4, this.getZ(), 20, 1.5, 0.2, 1.5, 0.02);
        sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 1.4F);
        sl.playSound(null, this.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 0.5F);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(this.blockPosition()).inflate(2.5, 1.5, 2.5),
                e -> e.isAlive() && !DemUnits.isDem(e))) {
            e.hurt(this.damageSources().fallingBlock(this), 6.0F);
            Vec3 push = e.position().subtract(this.position());
            push = push.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : push.normalize();
            e.push(push.x * 0.8, 0.4, push.z * 0.8);
        }
    }

    /** The doors open: the Bandersnatch come out, one to each side. */
    List<BandersnatchEntity> release() {
        released = true;
        List<BandersnatchEntity> crew = new ArrayList<>();
        if (!(this.level() instanceof ServerLevel sl)) return crew;
        for (int i = 0; i < load; i++) {
            BandersnatchEntity b = DateALiveMod.BANDERSNATCH.get().create(sl);
            if (b == null) continue;
            double angle = Math.PI * 2 * i / Math.max(1, load);
            b.setPos(this.getX() + Math.cos(angle) * 1.6, this.getY() + 0.6, this.getZ() + Math.sin(angle) * 1.6);
            b.finalizeSpawn(sl, sl.getCurrentDifficultyAt(b.blockPosition()), MobSpawnType.EVENT, null);
            if (rally != null) b.setHome(rally, 20);
            sl.addFreshEntity(b);
            crew.add(b);
        }
        sl.playSound(null, this.blockPosition(), SoundEvents.IRON_DOOR_OPEN, SoundSource.HOSTILE, 1.5F, 0.6F);
        DemRaidService.podLanded(sl, this, crew);
        return crew;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return landed();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        raid = tag.hasUUID("raid") ? tag.getUUID("raid") : null;
        load = tag.getInt("load");
        rally = NbtUtils.readBlockPos(tag, "rally").orElse(null);
        released = tag.getBoolean("released");
        if (tag.getBoolean("down")) this.entityData.set(LANDED, this.tickCount);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (raid != null) tag.putUUID("raid", raid);
        tag.putInt("load", load);
        if (rally != null) tag.put("rally", NbtUtils.writeBlockPos(rally));
        tag.putBoolean("released", released);
        tag.putBoolean("down", landed());
    }

    // ================================================================================================================ animations
    static final RawAnimation FALL_RAW = RawAnimation.begin().thenLoop("animation.dem_drop_pod.fall");
    static final RawAnimation OPEN_RAW = RawAnimation.begin().thenPlayAndHold("animation.dem_drop_pod.open");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "pod", 3, state -> {
            if (!landed()) return state.setAndContinue(FALL_RAW);
            if (this.tickCount - landedAt() >= OPEN_TICKS - 8) return state.setAndContinue(OPEN_RAW);
            return software.bernie.geckolib.animation.PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        if (cache == null) cache = GeckoLibUtil.createInstanceCache(this);
        return cache;
    }
}
