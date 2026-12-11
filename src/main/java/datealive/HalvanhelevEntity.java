package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * Halvanhelev, Sandalphon's final sword (the timeline is {@link Halvanhelev}, the drawing {@link HalvanhelevRenderer}, a
 * GeckoLib model). Called where you stand, facing the way you faced: Sandalphon's throne rises behind you and bursts, its
 * pieces gather above you into a giant sword, you bring it down ahead of you (in third person you're seen casting it,
 * {@link SpiritWeaponBody#cast}), everything along its line takes the blow, and ([sandalphon] breakTerrain) the ground is
 * carved into a trench; then it fades. It isn't saved with the world.
 */
public class HalvanhelevEntity extends Entity implements GeoEntity {
    /** Who cast it (their entity id, so everyone's game knows whose arms hold it), -1 for no one. */
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(HalvanhelevEntity.class, EntityDataSerializers.INT);
    /** The throne's crest gem turns and glows while it's there (animations/entity/halvanhelev.animation.json). */
    static final String HUM = "animation.halvanhelev.hum";

    /** The blow (times the caster's power). */
    static final float DAMAGE = 24.0F;
    /** How hard the view shakes for someone right there (degrees), fading out to SHAKE_RANGE blocks away. */
    static final float SHAKE = 3.5F;
    static final double SHAKE_RANGE = 48;

    private UUID owner;
    private int power = 4;
    /** GeckoLib's animation state for this one (made when it's first drawn). */
    private AnimatableInstanceCache cache;

    public HalvanhelevEntity(EntityType<? extends HalvanhelevEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Calls Halvanhelev for this player, with their power. */
    public static HalvanhelevEntity cast(ServerLevel level, Player player, int power) {
        HalvanhelevEntity e = new HalvanhelevEntity(DateALiveMod.HALVANHELEV.get(), level);
        e.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
        e.owner = player.getUUID();
        e.entityData.set(OWNER_ID, player.getId());
        e.power = Math.max(1, power);
        level.addFreshEntity(e);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 0.6F);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER_ID, -1);
    }

    /** The caster's entity id (-1: no one). */
    public int getOwnerId() {
        return this.entityData.get(OWNER_ID);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            if (this.tickCount == 1) HalvanhelevClient.started(this);
            if (this.tickCount == Halvanhelev.IMPACT) HalvanhelevClient.impact(this);
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        double[] throne = Halvanhelev.toWorld(Halvanhelev.THRONE, this.getYRot());
        double tx = this.getX() + throne[0], tz = this.getZ() + throne[2];
        if (this.tickCount < Halvanhelev.RISE_TICKS && this.tickCount % 2 == 0) {
            // the throne pushing up out of the ground
            level.sendParticles(ParticleTypes.CLOUD, tx, this.getY() + 0.2, tz, 6, 1.0, 0.1, 1.0, 0.02);
        }
        if (this.tickCount == Halvanhelev.BURST) {
            level.sendParticles(ParticleTypes.END_ROD, tx, this.getY() + 1.8, tz, 40, 1.0, 1.2, 1.0, 0.25);
            level.playSound(null, tx, this.getY(), tz, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 2.5F, 0.5F);
            level.playSound(null, tx, this.getY(), tz, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.PLAYERS, 1.2F, 0.6F);
        }
        if (this.tickCount > Halvanhelev.BURST && this.tickCount < Halvanhelev.GATHER_TICKS && this.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + Halvanhelev.PIVOT[1], this.getZ(), 6, 3.0, 2.0, 3.0, 0.05);
        }
        if (this.tickCount == Halvanhelev.SWING_START) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 3.0F, 0.35F);
        }
        if (this.tickCount == Halvanhelev.IMPACT) strike(level);
        double[][] trench = Halvanhelev.trench();
        for (int i = 0; i < trench.length; i++) {
            if (Halvanhelev.trenchTick(i) == this.tickCount) tear(level, trench[i]);
        }
        if (this.tickCount >= Halvanhelev.LIFETIME) this.discard();
    }

    /** The blow: everything along the line is hit, a roar. (The trench tears open over the next ticks, {@link #tear}.) */
    void strike(ServerLevel level) {
        float yaw = this.getYRot();
        Vec3 origin = this.position();
        Entity ownerEntity = owner == null ? null : level.getEntity(owner);
        double reach = Halvanhelev.TRENCH_LENGTH + Halvanhelev.HIT_WIDTH;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(reach))) {
            if (target == ownerEntity) continue;
            double[] p = Halvanhelev.toLocal(target.getX() - origin.x, target.getY() - origin.y, target.getZ() - origin.z, yaw);
            if (!Halvanhelev.hits(p)) continue;
            target.hurt(ownerEntity != null ? level.damageSources().indirectMagic(this, ownerEntity) : level.damageSources().magic(), DAMAGE * power);
            target.push(0, 0.6, 0);
        }
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4.0F, 0.5F);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0F, 0.7F);
    }

    /** One hole of the trench (local space) tears open: dust and a blast, and ([sandalphon] breakTerrain) the ground is gone. */
    void tear(ServerLevel level, double[] c) {
        double[] w = Halvanhelev.toWorld(c, this.getYRot());
        double x = this.getX() + w[0], y = this.getY() + w[1], z = this.getZ() + w[2];
        level.sendParticles(ParticleTypes.EXPLOSION, x, y + 1, z, 2, 1.0, 0.5, 1.0, 0.0);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y + 1.5, z, 2, 1.5, 0.3, 1.5, 0.0);
        if (DateALiveConfig.sandalphonBreakTerrain()) {
            BlockCarver.schedule(level, BlockPos.containing(x, y, z), Halvanhelev.TRENCH_RADIUS, Halvanhelev.TRENCH_FLAT, (pos, state, distSq, random) -> {
                if (!EnergySlashEntity.breakable(level, pos, state)) return null;
                if (random.nextInt(6) == 0) level.levelEvent(2001, pos, Block.getId(state));
                return Blocks.AIR.defaultBlockState();
            });
        }
    }

    // ================================================================================================================ GeckoLib
    /** The crest gem's hum, looping (the throne's pieces and the sword are moved by {@link HalvanhelevModel} from the timeline). */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation hum = RawAnimation.begin().thenLoop(HUM);
        controllers.add(new AnimationController<>(this, "hum", 0, state -> state.setAndContinue(hum)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        if (cache == null) cache = GeckoLibUtil.createInstanceCache(this);
        return cache;
    }

    /** Seen from far away (it's huge). */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    /** Not saved: it only lives a few seconds. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        power = Math.max(1, tag.getInt("Power"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Power", power);
    }
}
