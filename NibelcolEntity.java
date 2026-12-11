package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * A Nibelcol: one of Westcott's dolls, a girl's shape in black that flies in swarms. Fast and fragile: it dives in, strikes and
 * pulls back up, again and again. In a raid it swarms the Base Core (DemRaidService strikes for it) when there's nobody to fight.
 * It leaves a trail of darkness, and comes apart into it when it falls. The numbers are the config's [dem.nibelcol].
 */
public class NibelcolEntity extends Monster {
    private BlockPos rally;
    private int strikeCooldown;

    public NibelcolEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.xpReward = 4;
    }

    public static AttributeSupplier.Builder createAttributes() {
        DemThreat.NibelcolRules r = DemThreat.NibelcolRules.DEFAULT;
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, r.health())
                .add(Attributes.FLYING_SPEED, 0.9)
                .add(Attributes.MOVEMENT_SPEED, 0.45)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.ATTACK_DAMAGE, r.damage() / 10.0);
    }

    static DemThreat.NibelcolRules rules() {
        return DateALiveConfig.nibelcolRules();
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
        this.goalSelector.addGoal(1, new Dive(this));
        this.goalSelector.addGoal(5, new Circle(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, NibelcolEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, SpiritEntity.class, true));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        DemThreat.NibelcolRules r = rules();
        var health = this.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(Math.max(1, r.health()));
        var damage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) damage.setBaseValue(Math.max(0, r.damage()) / 10.0);
        this.setHealth(this.getMaxHealth());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    /** The point it swarms around (a raid's). */
    public void setRally(BlockPos pos) {
        this.rally = pos.immutable();
        this.restrictTo(pos, 32);
    }

    public BlockPos rally() {
        return rally;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return rally == null && super.removeWhenFarAway(distance);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            if (this.random.nextInt(2) == 0) {
                this.level().addParticle(ParticleTypes.SQUID_INK, this.getX() + (this.random.nextDouble() - 0.5) * 0.4, this.getY() + 0.6,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.4, 0, -0.02, 0);
            }
            return;
        }
        if (strikeCooldown > 0) strikeCooldown--;
    }

    /** Its claws, at a target within reach. */
    boolean strike(LivingEntity target) {
        if (strikeCooldown > 0) return false;
        this.doHurtTarget(target);
        this.playSound(SoundEvents.PHANTOM_BITE, 0.8F, 1.6F);
        strikeCooldown = 20;
        return true;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 0.7, this.getZ(), 24, 0.3, 0.5, 0.3, 0.08);
            sl.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 0.7, this.getZ(), 6, 0.2, 0.3, 0.2, 0.02);
        }
    }

    /** Sometimes a Nibelcol Fragment (the config's chance). */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (this.random.nextInt(100) < Math.max(0, rules().dropChance())) this.spawnAtLocation(new ItemStack(DateALiveMod.NIBELCOL_FRAGMENT.get()));
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    /** Dives at its target, strikes, and pulls back up before the next dive. */
    static final class Dive extends Goal {
        private final NibelcolEntity mob;
        private int climb;

        Dive(NibelcolEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = mob.getTarget();
            return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator()));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
            if (climb > 0) {
                climb--;
                Vec3 away = mob.position().subtract(t.position());
                Vec3 flat = new Vec3(away.x, 0, away.z);
                flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : flat.normalize();
                Vec3 to = t.position().add(flat.scale(5)).add(0, 4, 0);
                mob.getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.2);
                return;
            }
            mob.getMoveControl().setWantedPosition(t.getX(), t.getY() + t.getBbHeight() * 0.5, t.getZ(), 1.8);
            if (mob.distanceToSqr(t) < 2.4 * 2.4 && mob.strike(t)) climb = 14 + mob.getRandom().nextInt(10);
        }
    }

    /** Nobody to fight: it circles its rally point (or where it is). */
    static final class Circle extends Goal {
        private final NibelcolEntity mob;

        Circle(NibelcolEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.getTarget() == null && mob.getRandom().nextInt(20) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            BlockPos c = mob.rally() != null ? mob.rally() : mob.blockPosition();
            double angle = mob.getRandom().nextDouble() * Math.PI * 2, r = 4 + mob.getRandom().nextDouble() * 6;
            mob.getMoveControl().setWantedPosition(c.getX() + 0.5 + Math.cos(angle) * r, c.getY() + 3 + mob.getRandom().nextInt(5),
                    c.getZ() + 0.5 + Math.sin(angle) * r, 0.9);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (rally != null) tag.put("rally", NbtUtils.writeBlockPos(rally));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "rally").ifPresent(this::setRally);
    }
}
