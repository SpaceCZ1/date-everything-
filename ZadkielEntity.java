package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * Zadkiel: Yoshino's puppet grown into a giant frost rabbit you ride (right-click with the puppet, {@link ZadkielPuppetItem}).
 * You steer it like a horse and hold jump for a big hop; left-click swipes its claw (freezing what it hits), right-click blows
 * a cone of frost breath where you look (freezing things, and water into ice). It costs Reiryoku to call and each second you
 * ride; it vanishes when you get off (sneak), run out, or stop being a spirit. Water freezes under its feet. Its numbers are in
 * {@link ZadkielRide}; its model and animations are GeckoLib's ({@code zadkiel.geo.json}). It isn't saved with the world.
 */
public class ZadkielEntity extends PathfinderMob implements GeoEntity, PlayerRideableJumping {
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(ZadkielEntity.class, EntityDataSerializers.INT);
    /** What it's doing (a {@link ZadkielRide.Action}, -1 nothing) and since when (game time). */
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(ZadkielEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_TIME = SynchedEntityData.defineId(ZadkielEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VANISHING = SynchedEntityData.defineId(ZadkielEntity.class, EntityDataSerializers.BOOLEAN);

    static final String IDLE = "animation.zadkiel.idle", HOP = "animation.zadkiel.hop", CLAW = "animation.zadkiel.claw",
            BREATH = "animation.zadkiel.breath", APPEAR = "animation.zadkiel.appear", VANISH = "animation.zadkiel.vanish";
    static final int APPEAR_TICKS = 16, CLAW_TICKS = 12, BREATH_ANIM_TICKS = 24;

    private UUID owner;
    private int unridden, vanishTicks, breathLeft, clawAt = -1;
    private long nextClaw, nextBreath;
    /** How hard the next hop is (0..1), set from the jump bar. */
    private float jumpPending;
    /** Client: the last action it started playing. */
    private int lastActionTime = Integer.MIN_VALUE;
    private AnimatableInstanceCache cache;

    public ZadkielEntity(EntityType<? extends ZadkielEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 120.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_ID, -1);
        builder.define(ACTION, -1);
        builder.define(ACTION_TIME, 0);
        builder.define(VANISHING, false);
    }

    /** A mount, not a mob: it doesn't think for itself. */
    @Override
    protected void registerGoals() {}

    // ================================================================================================================ calling it
    /** Right-click with the puppet: your rabbit (yours if it's here, else a new one, if you can pay), and you're on it. */
    public static void summon(ServerLevel level, Player player) {
        for (ZadkielEntity z : level.getEntitiesOfClass(ZadkielEntity.class, player.getBoundingBox().inflate(16))) {
            if (player.getUUID().equals(z.owner) && !z.isVanishing() && z.getPassengers().isEmpty()) {
                player.startRiding(z);
                return;
            }
        }
        int power = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        boolean shido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int cost = ZadkielRide.summonCost(power, shido);
        if (!SpiritProgress.canPay(player, cost, "Summon Yoshinon")) return;
        ZadkielEntity z = new ZadkielEntity(DateALiveMod.ZADKIEL.get(), level);
        z.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        z.yBodyRot = z.yHeadRot = player.getYRot();
        if (!level.noCollision(z, z.getBoundingBox())) {
            player.displayClientMessage(Component.literal("§b[Zadkiel] There's no room for Zadkiel here."), true);
            return;
        }
        SpiritProgress.pay(player, cost, "Summon Yoshinon");
        z.owner = player.getUUID();
        z.entityData.set(OWNER_ID, player.getId());
        level.addFreshEntity(z);
        player.startRiding(z);
        level.playSound(null, z.getX(), z.getY(), z.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0F, 1.4F);
        level.playSound(null, z.getX(), z.getY(), z.getZ(), SoundEvents.SNOW_GOLEM_AMBIENT, SoundSource.PLAYERS, 1.5F, 0.6F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, z.getX(), z.getY() + 1.2, z.getZ(), 60, 1.2, 1.0, 1.2, 0.08);
    }

    public boolean isVanishing() {
        return this.entityData.get(VANISHING);
    }

    public int ownerId() {
        return this.entityData.get(OWNER_ID);
    }

    /** Off it goes: you're put down, it vanishes (its animation), then it's gone. */
    public void vanish() {
        if (this.level().isClientSide() || isVanishing()) return;
        this.entityData.set(VANISHING, true);
        this.ejectPassengers();
        vanishTicks = 0;
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.5F, 1.3F);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.2, this.getZ(), 50, 1.0, 1.0, 1.0, 0.05);
        }
    }

    // ================================================================================================================ riding
    @Override
    public LivingEntity getControllingPassenger() {
        return !isVanishing() && this.getFirstPassenger() instanceof Player p ? p : null;
    }

    /** Only its spirit can get on (right-clicking it gets her back on). */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isVanishing() && player.getUUID().equals(owner) && this.getPassengers().isEmpty()) {
            if (!this.level().isClientSide()) player.startRiding(this);
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        this.setRot(player.getYRot(), player.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
        if (this.isControlledByLocalInstance() && this.onGround()) {
            if (jumpPending > 0) {
                Vec3 v = this.getDeltaMovement();
                this.setDeltaMovement(v.x, ZadkielRide.jumpPower(jumpPending), v.z);
                if (travelVector.z > 0) {
                    float s = Mth.sin(this.getYRot() * Mth.DEG_TO_RAD), c = Mth.cos(this.getYRot() * Mth.DEG_TO_RAD);
                    this.setDeltaMovement(this.getDeltaMovement().add(-0.5F * s * jumpPending, 0, 0.5F * c * jumpPending));
                }
                this.hasImpulse = true;
            }
            jumpPending = 0;
        }
    }

    /** Steered like a horse: forward and to the sides, backing up slowly. */
    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float side = player.xxa * 0.5F, forward = player.zza;
        if (forward <= 0) forward *= 0.25F;
        return new Vec3(side, 0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    public void onPlayerJump(int jumpPower) {
        jumpPending = ZadkielRide.jumpScale(jumpPower);
    }

    @Override
    public boolean canJump() {
        return !isVanishing();
    }

    @Override
    public void handleStartJump(int jumpPower) {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RABBIT_JUMP, SoundSource.NEUTRAL, 1.5F, 0.5F);
    }

    @Override
    public void handleStopJump() {}

    // ================================================================================================================ life
    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) return;
        if (isVanishing()) {
            if (++vanishTicks >= ZadkielRide.VANISH_TICKS) this.discard();
            return;
        }
        Player o = owner == null ? null : level.getPlayerByUUID(owner);
        if (o == null || !o.isAlive() || !SpiritAbilities.isSpiritUser(o)) {
            vanish();
            return;
        }
        unridden = this.getControllingPassenger() == o ? 0 : unridden + 1;
        if (unridden > ZadkielRide.UNRIDDEN_TICKS) {
            vanish();
            return;
        }
        int power = o.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        boolean shido = !o.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        if (this.tickCount % 20 == 0 && unridden == 0 && !o.isCreative()) {
            int drain = ZadkielRide.drain(power, shido);
            if (!SpiritProgress.drain(o, drain, "Summon Yoshinon")) {
                o.displayClientMessage(Component.literal("§c[Zadkiel] You ran out of Reiryoku! Zadkiel fades."), true);
                vanish();
                return;
            }
        }
        if (clawAt >= 0 && this.tickCount >= clawAt) {
            clawAt = -1;
            claw(level, o, power, shido);
        }
        if (breathLeft > 0) {
            breathLeft--;
            breathe(level, o, power, shido, breathLeft % ZadkielRide.BREATH_HURT_EVERY == 0);
        }
        if (this.onGround() && this.tickCount % 2 == 0) freezeWater(level, this.blockPosition().below(), 3);
        if (this.tickCount % 4 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.0, this.getZ(), 1, 0.8, 0.6, 0.8, 0.01);
    }

    /** What the rider asked for (left-click: the claw, right-click: the breath), if it's ready and she can pay. */
    void command(Player rider, ZadkielRide.Action action) {
        if (isVanishing() || this.getControllingPassenger() != rider || !rider.getUUID().equals(owner)) return;
        long now = this.level().getGameTime();
        int power = rider.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        boolean shido = !rider.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        boolean claw = action == ZadkielRide.Action.CLAW;
        if (now < (claw ? nextClaw : nextBreath) || (claw ? clawAt >= 0 : breathLeft > 0)) return;
        int cost = claw ? ZadkielRide.clawCost(power, shido) : ZadkielRide.breathCost(power, shido);
        if (!SpiritProgress.canPay(rider, cost, "Summon Yoshinon")) return;
        SpiritProgress.pay(rider, cost, "Summon Yoshinon");
        this.entityData.set(ACTION, action.ordinal());
        this.entityData.set(ACTION_TIME, (int) now);
        if (claw) {
            nextClaw = now + ZadkielRide.CLAW_COOLDOWN;
            clawAt = this.tickCount + ZadkielRide.CLAW_HIT_TICK;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5F, 0.6F);
        } else {
            nextBreath = now + ZadkielRide.BREATH_COOLDOWN;
            breathLeft = ZadkielRide.BREATH_TICKS;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 2.0F, 0.5F);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.6F, 1.8F);
        }
    }

    /** The swipe lands: everything in the arc ahead takes the blow, frozen and slowed. */
    void claw(ServerLevel level, Player rider, int power, boolean shido) {
        float yaw = this.getYRot();
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(ZadkielRide.CLAW_REACH + 1))) {
            if (t == this || t == rider || t.isPassengerOfSameVehicle(rider)) continue;
            double[] p = Halvanhelev.toLocal(t.getX() - this.getX(), t.getY() - this.getY(), t.getZ() - this.getZ(), yaw);
            if (!ZadkielRide.clawHits(p)) continue;
            if (t.hurt(level.damageSources().indirectMagic(this, rider), ZadkielRide.clawDamage(power, shido))) {
                t.setTicksFrozen(Math.max(t.getTicksFrozen(), ZadkielRide.CLAW_FREEZE));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ZadkielRide.CLAW_SLOW, 2));
                t.knockback(0.6, Mth.sin(yaw * Mth.DEG_TO_RAD), -Mth.cos(yaw * Mth.DEG_TO_RAD));
                level.sendParticles(ParticleTypes.SNOWFLAKE, t.getX(), t.getY() + t.getBbHeight() * 0.6, t.getZ(), 12, 0.3, 0.4, 0.3, 0.05);
            }
        }
        double[] at = Halvanhelev.toWorld(new double[]{0, 1.2, 2.4}, yaw);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, this.getX() + at[0], this.getY() + at[1], this.getZ() + at[2], 2, 0.6, 0.2, 0.6, 0);
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX() + at[0], this.getY() + at[1], this.getZ() + at[2], 25, 1.2, 0.5, 1.2, 0.05);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 1.5F);
    }

    /** One tick of the frost breath, along where the rider looks: snow, and every few ticks the cone freezes what's in it. */
    void breathe(ServerLevel level, Player rider, int power, boolean shido, boolean hurt) {
        double[] m = Halvanhelev.toWorld(ZadkielRide.MOUTH, this.getYRot());
        Vec3 mouth = this.position().add(m[0], m[1], m[2]);
        Vec3 look = rider.getViewVector(1.0F);
        for (int i = 0; i < 8; i++) {
            Vec3 d = look.add((this.random.nextDouble() - 0.5) * 0.5, (this.random.nextDouble() - 0.5) * 0.4, (this.random.nextDouble() - 0.5) * 0.5).normalize();
            level.sendParticles(ParticleTypes.SNOWFLAKE, mouth.x, mouth.y, mouth.z, 0, d.x, d.y, d.z, 0.55 + this.random.nextDouble() * 0.3);
        }
        level.sendParticles(ParticleTypes.CLOUD, mouth.x + look.x, mouth.y + look.y, mouth.z + look.z, 0, look.x, look.y, look.z, 0.3);
        if (!hurt) return;
        double reach = ZadkielRide.BREATH_RANGE;
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth).inflate(reach))) {
            if (t == this || t == rider) continue;
            Vec3 c = t.position().add(0, t.getBbHeight() * 0.5, 0);
            if (!ZadkielRide.inBreath(c.x - mouth.x, c.y - mouth.y, c.z - mouth.z, look.x, look.y, look.z)) continue;
            t.hurt(level.damageSources().indirectMagic(this, rider), ZadkielRide.breathDamage(power, shido));
            t.setTicksFrozen(Math.min(t.getTicksRequiredToFreeze() + 120, t.getTicksFrozen() + ZadkielRide.BREATH_FREEZE));
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            t.clearFire();
        }
        // the ground it blows over: water freezes, fire goes out
        for (double d = 1.5; d <= reach; d += 1.5) {
            Vec3 p = mouth.add(look.scale(d));
            BlockPos at = BlockPos.containing(p);
            for (int dy = 0; dy >= -3; dy--) {
                BlockPos q = at.offset(0, dy, 0);
                if (level.getBlockState(q).is(Blocks.FIRE)) level.removeBlock(q, false);
                if (freezeWater(level, q, 1)) break;
            }
        }
    }

    /** Water sources at the top of the water around {@code center} turn to frosted ice (it melts back). True if any did. */
    static boolean freezeWater(ServerLevel level, BlockPos center, int radius) {
        boolean any = false;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            if (p.distSqr(center) > (radius + 0.5) * (radius + 0.5)) continue;
            if (!level.getBlockState(p).is(Blocks.WATER) || !level.getFluidState(p).isSource() || !level.getBlockState(p.above()).isAir()) continue;
            level.setBlockAndUpdate(p, Blocks.FROSTED_ICE.defaultBlockState());
            level.scheduleTick(p.immutable(), Blocks.FROSTED_ICE, Mth.nextInt(level.getRandom(), 60, 120));
            any = true;
        }
        return any;
    }

    // ================================================================================================================ toughness
    /** It doesn't take fall damage, can't freeze or drown, and its own rider can't hurt it. */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)) return true;
        if (owner != null && source.getEntity() instanceof Player p && owner.equals(p.getUUID())) return true;
        return super.isInvulnerableTo(source);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide() && owner != null && this.level().getPlayerByUUID(owner) instanceof Player o) {
            o.displayClientMessage(Component.literal("§b[Zadkiel] Zadkiel was beaten and fades back into the puppet."), true);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
    }

    // ================================================================================================================ GeckoLib
    private static final RawAnimation IDLE_RAW = RawAnimation.begin().thenLoop(IDLE), HOP_RAW = RawAnimation.begin().thenLoop(HOP),
            CLAW_RAW = RawAnimation.begin().thenPlay(CLAW), BREATH_RAW = RawAnimation.begin().thenPlay(BREATH),
            APPEAR_RAW = RawAnimation.begin().thenPlay(APPEAR), VANISH_RAW = RawAnimation.begin().thenPlayAndHold(VANISH);

    /**
     * Two layers: its legs (idle standing, hopping when it moves or is in the air), and what it does on top (appearing, the
     * claw, the breath, vanishing), from its synced state so everyone sees the same.
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 4, state ->
                state.setAndContinue(state.isMoving() || !this.onGround() ? HOP_RAW : IDLE_RAW)));
        controllers.add(new AnimationController<>(this, "action", 2, state -> {
            float pt = state.getPartialTick();
            if (isVanishing() || this.isDeadOrDying()) return state.setAndContinue(VANISH_RAW);
            int at = this.entityData.get(ACTION_TIME), action = this.entityData.get(ACTION);
            double since = this.level().getGameTime() - at + pt;
            if (action >= 0 && since >= 0 && since < (action == ZadkielRide.Action.CLAW.ordinal() ? CLAW_TICKS : BREATH_ANIM_TICKS)) {
                RawAnimation r = action == ZadkielRide.Action.CLAW.ordinal() ? CLAW_RAW : BREATH_RAW;
                if (at != lastActionTime) {
                    lastActionTime = at;
                    if (state.isCurrentAnimation(r)) state.resetCurrentAnimation();
                }
                return state.setAndContinue(r);
            }
            if (this.tickCount + pt < APPEAR_TICKS) return state.setAndContinue(APPEAR_RAW);
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        if (cache == null) cache = GeckoLibUtil.createInstanceCache(this);
        return cache;
    }
}
