package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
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
 * An Adeptus: one of DEM's ranked Wizards (3 to 10; lower is stronger), flying in a DEM CR-Unit with a laser blade. Her Territory
 * soaks up hits until it's down and comes back after a few seconds without one. She keeps her distance and fires laser bolts,
 * and closes in with the blade now and then. The two named ones, Ellen Mathers (Adeptus 1) and Artemisia Bell Ashcroft
 * (Adeptus 2), are bosses with a boss bar; beaten, they withdraw instead of dying. The numbers are the config's [dem.adeptus].
 */
public class AdeptusWizardEntity extends Monster {
    static final EntityDataAccessor<Integer> SHIELD = SynchedEntityData.defineId(AdeptusWizardEntity.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(AdeptusWizardEntity.class, EntityDataSerializers.INT);
    /** The named one she is (DemThreat.Named's ordinal), or -1. */
    static final EntityDataAccessor<Integer> NAMED = SynchedEntityData.defineId(AdeptusWizardEntity.class, EntityDataSerializers.INT);

    private BlockPos rally;
    private long lastHit;
    private int fireCooldown = 30, slashCooldown;
    private int maxShield;
    private boolean withdrawn;
    private ServerBossEvent bossBar;

    public AdeptusWizardEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        DemThreat.AdeptusRules r = DemThreat.AdeptusRules.DEFAULT;
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, DemThreat.adeptusHealth(10, r))
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.ATTACK_DAMAGE, r.bladeDamage() / 10.0);
    }

    static DemThreat.AdeptusRules rules() {
        return DateALiveConfig.adeptusRules();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHIELD, 0);
        builder.define(RANK, 10);
        builder.define(NAMED, -1);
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
        this.goalSelector.addGoal(5, new Hover(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AdeptusWizardEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, SpiritEntity.class, true));
    }

    // ================================================================================================================ who she is
    /** Her rank (3-10), or a named one (her own rank). Set before she's spawned. */
    public void setRank(int rank, DemThreat.Named named) {
        this.entityData.set(NAMED, named == null ? -1 : named.ordinal());
        this.entityData.set(RANK, named == null ? DemThreat.clampRank(rank) : named.rank);
    }

    public int rank() {
        return this.entityData.get(RANK);
    }

    public DemThreat.Named named() {
        return DemThreat.Named.of(this.entityData.get(NAMED));
    }

    public int shield() {
        return this.entityData.get(SHIELD);
    }

    /** Her name over her head: "Adeptus 7", or hers. */
    public String title() {
        DemThreat.Named n = named();
        return n != null ? n.title : "Adeptus " + rank();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        applyStats();
        DemThreat.Named n = named();
        if (n == null) {
            this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(DateALiveMod.DEM_MK3_HELMET.get()));
            this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(DateALiveMod.DEM_MK3_CHESTPLATE.get()));
            this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(DateALiveMod.DEM_MK3_LEGGINGS.get()));
            this.setItemSlot(EquipmentSlot.FEET, new ItemStack(DateALiveMod.DEM_MK3_BOOTS.get()));
        }
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(DateALiveMod.LASER_BLADE.get()));
        this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(DateALiveMod.AST_LASER_RIFLE.get()));
        for (EquipmentSlot s : EquipmentSlot.values()) this.setDropChance(s, 0.0F);
        this.setCustomName(Component.literal((n != null ? "§d" : "§5") + title()));
        this.setCustomNameVisible(true);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    /** The config's health, Territory and blade for her rank. */
    void applyStats() {
        DemThreat.AdeptusRules r = rules();
        DemThreat.Named n = named();
        int health = n != null ? DemThreat.namedHealth(n, r) : DemThreat.adeptusHealth(rank(), r);
        maxShield = n != null ? DemThreat.namedShield(n, r) : DemThreat.adeptusShield(rank(), r);
        set(Attributes.MAX_HEALTH, health);
        set(Attributes.ATTACK_DAMAGE, Math.max(0, n != null ? r.namedBladeDamage() : r.bladeDamage()) / 10.0);
        if (n == DemThreat.Named.ELLEN) set(Attributes.FLYING_SPEED, 0.85);
        this.setHealth(this.getMaxHealth());
        this.entityData.set(SHIELD, maxShield);
        if (n != null && bossBar == null) {
            bossBar = new ServerBossEvent(Component.literal(n.title + " · " + n.unit), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.PROGRESS);
        }
    }

    private void set(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, double v) {
        var inst = this.getAttribute(a);
        if (inst != null) inst.setBaseValue(v);
    }

    public void setRally(BlockPos pos) {
        this.rally = pos.immutable();
        this.restrictTo(pos, 40);
    }

    public BlockPos rally() {
        return rally;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return rally == null && named() == null && super.removeWhenFarAway(distance);
    }

    // ================================================================================================================ her Territory
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide() || withdrawn) return super.hurt(source, amount);
        if (this.isInvulnerableTo(source) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        int shield = shield();
        if (shield > 0 && amount > 0) {
            int[] left = Salvage.absorb(shield, Math.round(amount * 10));
            this.entityData.set(SHIELD, left[1]);
            this.lastHit = this.level().getGameTime();
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.0, this.getZ(), 10, 0.5, 0.6, 0.5, 0.2);
            }
            this.playSound(left[1] == 0 ? SoundEvents.SHIELD_BREAK : SoundEvents.SHIELD_BLOCK, 0.8F, 1.3F);
            if (source.getEntity() instanceof LivingEntity attacker && attacker != this) this.setLastHurtByMob(attacker);
            if (left[0] <= 0) return false;
            amount = left[0] / 10.0F;
        }
        if (amount > 0) this.lastHit = this.level().getGameTime();
        if (named() != null && rules().retreatPercent() > 0 && amount >= this.getHealth()) amount = Math.max(0.5F, this.getHealth() - 0.5F);   // she withdraws, she doesn't fall
        boolean hurt = super.hurt(source, amount);
        if (hurt && this.isAlive() && named() != null && DemThreat.retreats(this.getHealth(), this.getMaxHealth(), rules())) {
            withdraw(source.getEntity() instanceof LivingEntity l ? l : this.getLastHurtByMob());
        }
        return hurt;
    }

    /** A named Adeptus, beaten: she leaves what she carried and flies off. */
    void withdraw(LivingEntity by) {
        if (withdrawn || !(this.level() instanceof ServerLevel sl)) return;
        withdrawn = true;
        DemThreat.Named n = named();
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 1.0, this.getZ(), 60, 0.6, 1.0, 0.6, 0.2);
        sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
        sl.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.5F, 0.6F);
        String line = n == DemThreat.Named.ELLEN ? "\"...You're stronger than the report said. This isn't over.\"" : "\"Mission failed. Withdrawing.\"";
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(this) < 64 * 64) p.sendSystemMessage(Component.literal("§d" + title() + " withdraws: §f" + line));
        }
        this.spawnAtLocation(new ItemStack(DateALiveMod.ADEPTUS_INSIGNIA.get(), 3));
        this.spawnAtLocation(new ItemStack(DateALiveMod.REALIZER_CIRCUIT.get(), 2));
        this.spawnAtLocation(new ItemStack(DateALiveMod.BANDERSNATCH_CORE.get()));
        DemRaidService.namedBeaten(this, by);
        if (bossBar != null) bossBar.removeAllPlayers();
        this.discard();
    }

    public boolean withdrawn() {
        return withdrawn;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(named() != null ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 0.2, this.getZ(), 0, -0.06, 0);
            }
            return;
        }
        if (fireCooldown > 0) fireCooldown--;
        if (slashCooldown > 0) slashCooldown--;
        if (this.tickCount % 20 == 0 && maxShield > 0) {
            long since = this.level().getGameTime() - lastHit;
            if (since >= 100 && shield() < maxShield) this.entityData.set(SHIELD, Math.min(maxShield, shield() + Math.max(1, maxShield / 20)));
        }
        if (bossBar != null) bossBar.setProgress(Math.max(0F, Math.min(1F, this.getHealth() / this.getMaxHealth())));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (bossBar != null) bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bossBar != null) bossBar.removePlayer(player);
    }

    // ================================================================================================================ her attacks
    void shoot(LivingEntity target) {
        DemThreat.AdeptusRules r = rules();
        Vec3 from = new Vec3(this.getX(), this.getY() + this.getBbHeight() * 0.75, this.getZ());
        Vec3 dir = target.position().add(0, target.getBbHeight() * 0.55, 0).subtract(from).normalize();
        AstLaserEntity laser = new AstLaserEntity(this.level(), this);
        laser.damage = Math.max(0, r.laserDamage()) / 10.0F * (named() != null ? 1.5F : 1.0F);
        laser.setPos(from.x + dir.x * 0.8, from.y, from.z + dir.z * 0.8);
        laser.shoot(dir.x, dir.y, dir.z, 3.4F, named() != null ? 0.5F : 1.5F);
        this.level().addFreshEntity(laser);
        this.level().playSound(null, this.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.2F, 2.0F);
        fireCooldown = Math.max(5, r.fireTicks() / (named() == DemThreat.Named.ARTEMISIA ? 2 : 1));
    }

    void slash(LivingEntity target) {
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        this.doHurtTarget(target);
        this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 1.1F);
        slashCooldown = named() == DemThreat.Named.ELLEN ? 14 : 28;
    }

    /** Hovers out of reach, circling and firing; in for the blade now and then (Ellen more often). */
    static final class Attack extends Goal {
        private final AdeptusWizardEntity mob;
        private int dash, strafe = 1, strafeTicks;

        Attack(AdeptusWizardEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = mob.getTarget();
            return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator()));
        }

        @Override
        public void stop() {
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
            mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
            double d = mob.distanceTo(t);
            if (d < 3.0 && mob.slashCooldown <= 0) mob.slash(t);
            if (dash > 0) {
                dash--;
                mob.getMoveControl().setWantedPosition(t.getX(), t.getY() + 0.5, t.getZ(), 1.8);
                return;
            }
            int odds = mob.named() == DemThreat.Named.ELLEN ? 30 : 110;
            if (mob.slashCooldown <= 0 && mob.getRandom().nextInt(odds) == 0) {
                dash = 25;
                return;
            }
            if (--strafeTicks <= 0) {
                strafeTicks = 30 + mob.getRandom().nextInt(40);
                strafe = mob.getRandom().nextBoolean() ? 1 : -1;
            }
            Vec3 away = mob.position().subtract(t.position());
            Vec3 flat = new Vec3(away.x, 0, away.z);
            flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : flat.normalize();
            Vec3 want = t.position().add(flat.scale(7)).add(new Vec3(-flat.z, 0, flat.x).scale(strafe * 3.5)).add(0, 3.5, 0);
            mob.getMoveControl().setWantedPosition(want.x, want.y, want.z, 1.0);
            if (mob.fireCooldown <= 0 && d < 36 && mob.hasLineOfSight(t)) mob.shoot(t);
        }
    }

    /** Nobody to fight: she hovers over her rally point (or where she is). */
    static final class Hover extends Goal {
        private final AdeptusWizardEntity mob;

        Hover(AdeptusWizardEntity mob) {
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
            BlockPos c = mob.rally() != null ? mob.rally() : mob.blockPosition();
            double angle = mob.getRandom().nextDouble() * Math.PI * 2, r = 8 + mob.getRandom().nextDouble() * 6;
            mob.getMoveControl().setWantedPosition(c.getX() + 0.5 + Math.cos(angle) * r, c.getY() + 8 + mob.getRandom().nextInt(4),
                    c.getZ() + 0.5 + Math.sin(angle) * r, 0.7);
        }
    }

    // ================================================================================================================ the rest
    /** An Adeptus Insignia (two from rank 5 up), and sometimes a Realizer Circuit. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        this.spawnAtLocation(new ItemStack(DateALiveMod.ADEPTUS_INSIGNIA.get(), rank() <= 5 ? 2 : 1));
        if (this.random.nextInt(3) == 0) this.spawnAtLocation(new ItemStack(DateALiveMod.REALIZER_CIRCUIT.get()));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (bossBar != null) bossBar.removeAllPlayers();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (rally != null) tag.put("rally", NbtUtils.writeBlockPos(rally));
        tag.putInt("rank", rank());
        tag.putInt("named", this.entityData.get(NAMED));
        tag.putInt("shield", shield());
        tag.putInt("maxShield", maxShield);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "rally").ifPresent(this::setRally);
        this.entityData.set(RANK, tag.contains("rank") ? tag.getInt("rank") : 10);
        this.entityData.set(NAMED, tag.contains("named") ? tag.getInt("named") : -1);
        this.entityData.set(SHIELD, Math.max(0, tag.getInt("shield")));
        maxShield = tag.getInt("maxShield");
        DemThreat.Named n = named();
        if (n != null && bossBar == null) {
            bossBar = new ServerBossEvent(Component.literal(n.title + " · " + n.unit), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.PROGRESS);
        }
    }
}
