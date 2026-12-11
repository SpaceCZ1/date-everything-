package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * A Bandersnatch: DEM's unmanned Wizard unit, a hovering armored frame with a laser arm and a blade arm. They guard the crashed
 * ships (ShipCoreBlockEntity launches them in waves). One keeps its distance and fires laser bolts, darts in now and then to
 * slash with its blade, and stays near the wreck it guards. Its Territory soaks up hits until it's down, and comes back after a
 * few seconds without one (the shell around it shows while it's up). They drop Bandersnatch Plating, and sometimes a core.
 * The numbers are the config's [bandersnatch].
 */
public class BandersnatchEntity extends Monster implements GeoEntity {
    static final EntityDataAccessor<Integer> SHIELD = SynchedEntityData.defineId(BandersnatchEntity.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(BandersnatchEntity.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> ACTION_TIME = SynchedEntityData.defineId(BandersnatchEntity.class, EntityDataSerializers.INT);
    public static final int SHOOT = 1, SLASH = 2;
    static final int SHOOT_TICKS = 12, SLASH_TICKS = 14;

    static final RawAnimation IDLE_RAW = RawAnimation.begin().thenLoop("animation.bandersnatch.idle");
    static final RawAnimation FLY_RAW = RawAnimation.begin().thenLoop("animation.bandersnatch.fly");
    static final RawAnimation SHOOT_RAW = RawAnimation.begin().thenPlay("animation.bandersnatch.shoot");
    static final RawAnimation SLASH_RAW = RawAnimation.begin().thenPlay("animation.bandersnatch.slash");

    private AnimatableInstanceCache cache;
    private int lastActionTime = Integer.MIN_VALUE;
    private BlockPos home;
    private int homeRange = 24;
    private long lastHit;
    private int fireCooldown = 20, slashCooldown;

    public BandersnatchEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        Salvage.BandersnatchRules r = Salvage.BandersnatchRules.DEFAULT;
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, r.health())
                .add(Attributes.ARMOR, r.armor())
                .add(Attributes.FLYING_SPEED, 0.55)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.ATTACK_DAMAGE, r.bladeDamage() / 10.0);
    }

    static Salvage.BandersnatchRules rules() {
        return DateALiveConfig.bandersnatchRules();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHIELD, 0);
        builder.define(ACTION, 0);
        builder.define(ACTION_TIME, -1000);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new Attack(this));
        this.goalSelector.addGoal(5, new Patrol(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, BandersnatchEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Spawned: the config's numbers, and its Territory up. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        Salvage.BandersnatchRules r = rules();
        setBase(Attributes.MAX_HEALTH, r.health());
        setBase(Attributes.ARMOR, r.armor());
        setBase(Attributes.ATTACK_DAMAGE, r.bladeDamage() / 10.0);
        this.setHealth(this.getMaxHealth());
        this.entityData.set(SHIELD, Math.max(0, r.shield()));
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    private void setBase(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, double v) {
        var inst = this.getAttribute(a);
        if (inst != null) inst.setBaseValue(v);
    }

    // ================================================================================================================ its wreck
    /** The wreck it guards (its core): it stays within {@code range} of it. */
    public void setHome(BlockPos pos, int range) {
        this.home = pos.immutable();
        this.homeRange = Math.max(8, range);
        this.restrictTo(pos, this.homeRange + 8);
    }

    public BlockPos home() { return home; }

    public int shield() { return this.entityData.get(SHIELD); }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return home == null && super.removeWhenFarAway(distance);
    }

    // ================================================================================================================ its Territory
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide() || this.isInvulnerableTo(source) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        int shield = shield();
        if (shield > 0 && amount > 0) {
            int[] left = Salvage.absorb(shield, Math.round(amount * 10));
            this.entityData.set(SHIELD, left[1]);
            this.lastHit = this.level().getGameTime();
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 0.8, this.getZ(), 10, 0.5, 0.5, 0.5, 0.2);
            }
            this.playSound(left[1] == 0 ? SoundEvents.SHIELD_BREAK : SoundEvents.SHIELD_BLOCK, 0.8F, 1.5F);
            if (source.getEntity() instanceof LivingEntity attacker && attacker != this) this.setLastHurtByMob(attacker);
            if (left[0] <= 0) return false;                                // the Territory took all of it
            amount = left[0] / 10.0F;
        }
        if (amount > 0) this.lastHit = this.level().getGameTime();
        return super.hurt(source, amount);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, this.getX() + (this.random.nextDouble() - 0.5) * 0.6, this.getY() - 0.1,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.6, 0, -0.08, 0);
            }
            return;
        }
        if (fireCooldown > 0) fireCooldown--;
        if (slashCooldown > 0) slashCooldown--;
        if (this.tickCount % 20 == 0) {
            Salvage.BandersnatchRules r = rules();
            int since = (int) ((this.level().getGameTime() - lastHit) / 20);
            int next = Salvage.regen(shield(), Math.max(0, r.shield()), since, r);
            if (next != shield()) this.entityData.set(SHIELD, next);
        }
        if (home != null && this.getTarget() == null && this.distanceToSqr(home.getX() + 0.5, home.getY() + 6, home.getZ() + 0.5) > (double) (homeRange + 8) * (homeRange + 8)) {
            this.getMoveControl().setWantedPosition(home.getX() + 0.5, home.getY() + 6, home.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {
    }

    // ================================================================================================================ its attacks
    void act(int action) {
        this.entityData.set(ACTION, action);
        this.entityData.set(ACTION_TIME, (int) this.level().getGameTime());
    }

    /** A laser bolt at its target. */
    void shoot(LivingEntity target) {
        Salvage.BandersnatchRules r = rules();
        Vec3 from = new Vec3(this.getX(), this.getY() + this.getBbHeight() * 0.6, this.getZ());
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.55, 0);
        Vec3 dir = to.subtract(from).normalize();
        AstLaserEntity laser = new AstLaserEntity(this.level(), this);
        laser.damage = Math.max(0, r.laserDamage()) / 10.0F;
        laser.setPos(from.x + dir.x * 0.8, from.y, from.z + dir.z * 0.8);
        laser.shoot(dir.x, dir.y, dir.z, 3.2F, 1.5F);
        this.level().addFreshEntity(laser);
        this.level().playSound(null, this.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.2F, 2.2F);
        fireCooldown = Math.max(5, r.fireTicks());
        act(SHOOT);
    }

    /** The blade, at a target within reach. */
    void slash(LivingEntity target) {
        this.doHurtTarget(target);
        this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 1.3F);
        slashCooldown = 30;
        act(SLASH);
    }

    /** Hovers at its distance from the target, circling, firing when it has a line; darts in to slash now and then. */
    static final class Attack extends Goal {
        private final BandersnatchEntity mob;
        private int dash, strafe = 1, strafeTicks;

        Attack(BandersnatchEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = mob.getTarget();
            return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator()));
        }

        @Override
        public boolean canContinueToUse() {
            if (!canUse()) return false;
            BlockPos h = mob.home();
            LivingEntity t = mob.getTarget();
            double reach = mob.homeRange + 16;
            return h == null || t.distanceToSqr(h.getX() + 0.5, h.getY() + 0.5, h.getZ() + 0.5) <= reach * reach;   // it won't chase far from its wreck
        }

        @Override
        public void stop() {
            mob.setTarget(null);
            dash = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            Salvage.BandersnatchRules r = rules();
            mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
            double d = mob.distanceTo(t);
            if (d < 3.2 && mob.slashCooldown <= 0) mob.slash(t);
            if (dash > 0) {
                dash--;
                mob.getMoveControl().setWantedPosition(t.getX(), t.getY() + 0.5, t.getZ(), 1.6);
                return;
            }
            if (mob.slashCooldown <= 0 && d < r.keepAway() + 2 && mob.getRandom().nextInt(90) == 0) {
                dash = 30;                                                   // in for the blade
                return;
            }
            if (--strafeTicks <= 0) {
                strafeTicks = 40 + mob.getRandom().nextInt(40);
                strafe = mob.getRandom().nextBoolean() ? 1 : -1;
            }
            Vec3 away = mob.position().subtract(t.position());
            Vec3 flat = new Vec3(away.x, 0, away.z);
            if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(1, 0, 0);
            flat = flat.normalize();
            Vec3 side = new Vec3(-flat.z, 0, flat.x).scale(strafe * 3.0);
            Vec3 want = t.position().add(flat.scale(Math.max(3, r.keepAway()))).add(side).add(0, 3.0, 0);
            mob.getMoveControl().setWantedPosition(want.x, want.y, want.z, 1.0);
            if (mob.fireCooldown <= 0 && d < 32 && mob.hasLineOfSight(t)) mob.shoot(t);
        }
    }

    /** No target: drifts about over its wreck (or where it is). */
    static final class Patrol extends Goal {
        private final BandersnatchEntity mob;

        Patrol(BandersnatchEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.getTarget() == null && mob.getRandom().nextInt(40) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            BlockPos c = mob.home() != null ? mob.home() : mob.blockPosition();
            int range = mob.home() != null ? Math.min(12, mob.homeRange) : 8;
            double x = c.getX() + 0.5 + (mob.getRandom().nextDouble() * 2 - 1) * range;
            double z = c.getZ() + 0.5 + (mob.getRandom().nextDouble() * 2 - 1) * range;
            double y = (mob.home() != null ? c.getY() + 5 : mob.getY()) + mob.getRandom().nextInt(5);
            mob.getMoveControl().setWantedPosition(x, y, z, 0.6);
        }
    }

    // ================================================================================================================ sounds
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    // ================================================================================================================ saving
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("home", NbtUtils.writeBlockPos(home));
        tag.putInt("homeRange", homeRange);
        tag.putInt("shield", shield());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "home").ifPresent(p -> setHome(p, tag.getInt("homeRange")));
        this.entityData.set(SHIELD, Math.max(0, tag.getInt("shield")));
    }

    // ================================================================================================================ animations
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, state ->
                state.setAndContinue(state.isMoving() ? FLY_RAW : IDLE_RAW)));
        controllers.add(new AnimationController<>(this, "action", 2, state -> {
            int at = this.entityData.get(ACTION_TIME), action = this.entityData.get(ACTION);
            double since = this.level().getGameTime() - at + state.getPartialTick();
            int length = action == SLASH ? SLASH_TICKS : SHOOT_TICKS;
            if ((action == SHOOT || action == SLASH) && since >= 0 && since < length) {
                RawAnimation r = action == SLASH ? SLASH_RAW : SHOOT_RAW;
                if (at != lastActionTime) {
                    lastActionTime = at;
                    if (state.isCurrentAnimation(r)) state.resetCurrentAnimation();
                }
                return state.setAndContinue(r);
            }
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        if (cache == null) cache = GeckoLibUtil.createInstanceCache(this);
        return cache;
    }
}
