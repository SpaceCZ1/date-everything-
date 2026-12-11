package datealive;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;
import java.util.function.IntSupplier;

/**
 * A Realizer Shuttle (docs/31): a Ratatoskr Pod (one seat) or a DEM Drop-Cruiser (three), built on an Orbital Launch Pad. Its
 * pilot flies it: forward and sideways as on foot, up with jump, down with sprint. Its battery runs the flight; its Condensed
 * Reiryoku Cells are burned to break orbit (climb past the launch altitude). In orbit, flying down out of the field takes it
 * back to Earth. Sneak-right-click it for its cargo. Parked on a pad, it's charged and fuelled from the pad's console.
 */
public class ShuttleEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> BATTERY = SynchedEntityData.defineId(ShuttleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CELLS = SynchedEntityData.defineId(ShuttleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FREE = SynchedEntityData.defineId(ShuttleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> THRUST = SynchedEntityData.defineId(ShuttleEntity.class, EntityDataSerializers.BOOLEAN);

    /** The pilot's up (1) and down (2) keys: set by the client (ShuttleClient); nothing on a server. */
    public static IntSupplier KEYS = () -> 0;

    private UUID owner;
    /** An Adeptus Lunar Booster on board (docs/36): it can leave orbit for the Moon. */
    private boolean booster;
    private int empties;
    private final SimpleContainer cargo;
    private AnimatableInstanceCache cache;
    private double lastX, lastY, lastZ;
    private boolean warned;

    public ShuttleEntity(EntityType<? extends ShuttleEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.cargo = new SimpleContainer(design().cargoRows * 9);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.ARMOR, 8.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(BATTERY, 0);
        b.define(CELLS, 0);
        b.define(FREE, false);
        b.define(THRUST, false);
    }

    // ================================================================================================================ what it is
    public Orbit.Design design() {
        return this.getType() == DateALiveMod.DROP_CRUISER.get() ? Orbit.Design.CRUISER : Orbit.Design.POD;
    }

    public Orbit.DesignRules rules() {
        return Orbit.rules(design(), DateALiveConfig.podRules(), DateALiveConfig.cruiserRules());
    }

    public int battery() { return this.entityData.get(BATTERY); }
    public void setBattery(int fe) { this.entityData.set(BATTERY, Math.max(0, Math.min(rules().battery(), fe))); }
    public int cells() { return this.entityData.get(CELLS); }
    public void setCells(int n) { this.entityData.set(CELLS, Math.max(0, Math.min(rules().cellCapacity(), n))); }
    public int empties() { return empties; }
    public void setEmpties(int n) { empties = Math.max(0, n); }
    public SimpleContainer cargo() { return cargo; }
    public UUID owner() { return owner; }
    public void setOwner(UUID u) { owner = u; }
    public boolean booster() { return booster; }
    public void setBooster(boolean on) { booster = on; }

    /** Whether it may fly now: battery left, or shuttleFuel off. */
    public boolean powered() {
        return battery() > 0 || this.entityData.get(FREE);
    }

    public boolean thrusting() { return this.entityData.get(THRUST); }

    /** Fresh from the pad: full hull. */
    public void built(UUID by) {
        setOwner(by);
        var hp = this.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(rules().hullHp());
        this.setHealth(this.getMaxHealth());
    }

    // ================================================================================================================ riding
    @Override
    public LivingEntity getControllingPassenger() {
        return this.getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return this.getPassengers().size() < design().seats;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide()) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(DateALiveMod.LUNAR_BOOSTER.get())) {                 // installing a booster (docs/36)
            if (booster) {
                player.displayClientMessage(Component.literal("§7This shuttle already has an Adeptus Lunar Booster"), true);
                return InteractionResult.CONSUME;
            }
            booster = true;
            if (!player.getAbilities().instabuild) held.shrink(1);
            player.displayClientMessage(Component.literal("§bAdeptus Lunar Booster installed: §7climb past " + DateALiveConfig.moonTravel().leaveOrbitY() + " in orbit to leave for the Moon"), true);
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) ModAdvancements.award(sp, "lunar_booster");
            this.playSound(SoundEvents.ANVIL_USE, 0.6F, 1.4F);
            return InteractionResult.CONSUME;
        }
        if (player.isSecondaryUseActive()) {
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> design().cargoRows == 3 ? ChestMenu.threeRows(id, inv, cargo) : ChestMenu.oneRow(id, inv, cargo),
                    Component.literal(design().title + " cargo")));
            return InteractionResult.CONSUME;
        }
        if (!DateALiveConfig.padRules().anyoneBoards() && owner != null && !owner.equals(player.getUUID())) {
            player.displayClientMessage(Component.literal("§cThis shuttle isn't yours"), true);
            return InteractionResult.CONSUME;
        }
        if (!canAddPassenger(player)) {
            player.displayClientMessage(Component.literal("§cNo free seat"), true);
            return InteractionResult.CONSUME;
        }
        player.startRiding(this);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        this.setRot(player.getYRot(), 0);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travel) {
        return new Vec3(player.xxa, 0, player.zza);
    }

    /** Flown by its pilot (on the pilot's game), or left to drift (on the server). */
    @Override
    public void travel(Vec3 input) {
        Vec3 now = this.getDeltaMovement();
        Orbit.Vel v;
        if (this.getControllingPassenger() instanceof Player) {
            int keys = KEYS.getAsInt();
            int vertical = (keys & 1) != 0 ? 1 : (keys & 2) != 0 ? -1 : 0;
            v = Orbit.fly(new Orbit.Vel(now.x, now.y, now.z), input.z, input.x, vertical, this.getYRot(), powered(), rules());
        } else {
            v = powered() ? new Orbit.Vel(now.x * 0.8, now.y * 0.8, now.z * 0.8) : Orbit.fly(new Orbit.Vel(now.x, now.y, now.z), 0, 0, 0, 0, false, rules());
        }
        Vec3 nv = new Vec3(v.x(), v.y(), v.z());
        this.setDeltaMovement(nv);
        this.move(MoverType.SELF, nv);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ================================================================================================================ the server's side
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel level)) return;
        boolean free = !level.getGameRules().getBoolean(DateALiveMod.SHUTTLE_FUEL_RULE);
        if (this.entityData.get(FREE) != free) this.entityData.set(FREE, free);
        double moved = Math.sqrt(Math.pow(this.getX() - lastX, 2) + Math.pow(this.getY() - lastY, 2) + Math.pow(this.getZ() - lastZ, 2));
        lastX = this.getX(); lastY = this.getY(); lastZ = this.getZ();
        Player pilot = this.getControllingPassenger() instanceof Player p ? p : null;
        boolean thrust = pilot != null && powered() && moved > 0.05 && moved < 20;
        if (this.entityData.get(THRUST) != thrust) this.entityData.set(THRUST, thrust);
        if (pilot != null && !free && battery() > 0) {
            setBattery(battery() - Orbit.fePerTick(moved > 20 ? 0 : moved, rules()));
            if (battery() == 0) pilot.displayClientMessage(Component.literal("§cBattery empty: the shuttle is sinking"), true);
        }
        if (pilot != null && this.tickCount % 10 == 0 && battery() > 0) {
            pilot.displayClientMessage(Component.literal("§b" + Orbit.gauge(Orbit.percent(battery(), rules().battery()), cells(), rules().cellCapacity(), this.getBlockY(),
                    level.dimension().equals(Level.OVERWORLD), DateALiveConfig.orbitTravelRules()) + MoonService.gaugeHint(this, level)), true);
        }
        if (thrust && this.tickCount % 4 == 0) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, this.getX(), this.getY() + 0.2, this.getZ(), 3, 0.3, 0.05, 0.3, 0.01);
        }
        OrbitService.crossing(this, level);
        if (!this.isRemoved() && this.level() == level) MoonService.crossing(this, level);   // the Moon (docs/36)
    }

    /** Breaking orbit: burns its cells (unless shuttleFuel is off); false, and its pilot told, if it hasn't enough. */
    public boolean burnForOrbit(ServerLevel level) {
        if (!level.getGameRules().getBoolean(DateALiveMod.SHUTTLE_FUEL_RULE)) return true;
        int need = rules().orbitCells();
        if (cells() < need) {
            if (!warned && this.getControllingPassenger() instanceof Player p)
                p.displayClientMessage(Component.literal("§cNot enough fuel to break orbit: " + need + (need == 1 ? " cell" : " cells") + " needed"), true);
            warned = true;
            return false;
        }
        warned = false;
        setCells(cells() - need);
        setEmpties(empties + need);
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide() && !this.level().getGameRules().getBoolean(DateALiveMod.SHUTTLE_DAMAGE_RULE)
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recent) {
        super.dropCustomDeathLoot(level, source, recent);
        for (ItemStack s : cargo.removeAllItems()) this.spawnAtLocation(s);
        Orbit.DesignRules r = rules();
        this.spawnAtLocation(new ItemStack(DateALiveMod.SHUTTLE_HULL_PLATING.get(), Math.max(1, r.hull() / 2)));
        this.spawnAtLocation(new ItemStack(DateALiveMod.HEAT_SHIELD_TILE.get(), Math.max(1, r.shields() / 2)));
        if (booster) this.spawnAtLocation(new ItemStack(DateALiveMod.LUNAR_BOOSTER.get()));
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.5F, 0.8F);
    }

    // ================================================================================================================ saving
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("battery", battery());
        tag.putInt("cells", cells());
        tag.putInt("empties", empties);
        if (owner != null) tag.putUUID("owner", owner);
        tag.putBoolean("booster", booster);
        tag.put("cargo", cargo.createTag(this.registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBattery(tag.getInt("battery"));
        setCells(tag.getInt("cells"));
        empties = tag.getInt("empties");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        booster = tag.getBoolean("booster");
        if (tag.contains("cargo")) cargo.fromTag(tag.getList("cargo", 10), this.registryAccess());
    }

    // ================================================================================================================ its look
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.shuttle.idle"), FLY = RawAnimation.begin().thenLoop("animation.shuttle.thrust");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "engines", 4, state -> state.setAndContinue(thrusting() ? FLY : IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        if (cache == null) cache = GeckoLibUtil.createInstanceCache(this);
        return cache;
    }
}
