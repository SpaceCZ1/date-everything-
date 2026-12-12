package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;
import java.util.List;

/**
 * A Reiryoku turret. It runs on a fissure's Reiryoku: from a Reiryoku Container in its slot (the empty one comes out), or drawn
 * through Reiryoku Conduits from a Fissure Extractor or placed containers. The Beam Turret picks off one target at a time at long
 * range (and burns through a Territory faster); the Pulse Turret hits everything near it at once (for swarms). They fire at DEM's
 * units, and by the config the AST and other monsters; never at players, spirits, pets or villagers.
 */
public class ReiryokuTurretBlockEntity extends PowerBlockEntity implements ReiryokuNode, GeoBlockEntity {
    public static final int IN = 0, OUT = 1;

    public enum Status {
        READY("§aReady"), FIRING("§aFiring"), EMPTY("§cNo Reiryoku");

        public final String text;

        Status(String text) {
            this.text = text;
        }
    }

    private int store, cooldown, retarget;
    private int targetId = -1;
    private long lastFire = -1000;
    private int shownTarget = -2;
    private long kills;
    private Status status = Status.EMPTY;

    public ReiryokuTurretBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.REIRYOKU_TURRET_BE.get(), pos, state, 0, 0, 0, 2);
    }

    static DemThreat.TurretRules rules() {
        return DateALiveConfig.turretRules();
    }

    /** The Pulse Turret (the other is the Beam Turret). */
    public boolean pulse() {
        return getBlockState().is(DateALiveMod.REIRYOKU_PULSE_TURRET.get());
    }

    public int store() { return store; }
    public int targetId() { return targetId; }
    public long lastFire() { return lastFire; }

    public void setStore(int v) {
        store = Math.max(0, Math.min(v, rules().buffer()));
        setChanged();
    }

    public int range() {
        return pulse() ? rules().pulseRange() : rules().beamRange();
    }

    public int cost() {
        return pulse() ? rules().pulseCost() : rules().beamCost();
    }

    public int fireTicks() {
        return Math.max(1, pulse() ? rules().pulseTicks() : rules().beamTicks());
    }

    public Vec3 muzzle() {
        return new Vec3(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.85, this.worldPosition.getZ() + 0.5);
    }

    @Override
    protected void tick() {
        if (this.level == null) return;
        DemThreat.TurretRules r = rules();
        refill(r);
        if (cooldown > 0) cooldown--;
        if (--retarget <= 0) {
            retarget = 5;
            LivingEntity t = pulse() ? nearest(r) : pick(r);
            setTarget(t == null ? -1 : t.getId());
        }
        boolean can = DemThreat.canFire(store, cost());
        status = !can ? Status.EMPTY : targetId >= 0 ? Status.FIRING : Status.READY;
        if (cooldown <= 0 && can && targetId >= 0) {
            if (pulse()) pulseFire(r);
            else beamFire(r);
        }
        setActive(can);
    }

    /**
     * Fills its store from the container in its slot (an emptied one goes to the other slot; one of a stack is only drained when
     * it empties all the way), then through the conduits beside it.
     */
    void refill(DemThreat.TurretRules r) {
        int max = Math.max(1, r.buffer());
        ItemStack in = inventory.getStackInSlot(IN);
        if (store < max && ReiryokuContainerItem.isContainer(in) && ReiryokuContainerItem.amount(in) > 0) {
            int[] after = DemThreat.drain(ReiryokuContainerItem.amount(in), store, max);
            if (after[0] <= 0) {
                ItemStack empty = new ItemStack(in.getItem());
                if (fits(OUT, empty)) {
                    store = after[1];
                    output(OUT, empty);
                    ItemStack rest = in.copy();
                    rest.shrink(1);
                    inventory.setStackInSlot(IN, rest.isEmpty() ? ItemStack.EMPTY : rest);
                    setChanged();
                }
            } else if (in.getCount() == 1) {
                store = after[1];
                ItemStack one = in.copy();
                ReiryokuContainerItem.set(one, after[0], ReiryokuContainerItem.max(in));
                inventory.setStackInSlot(IN, one);
                setChanged();
            }
        }
        if (store < max && this.level.getGameTime() % 5 == 0) {
            int got = ReiryokuNet.drawAround(this.level, this.worldPosition, max - store);
            if (got > 0) {
                store += got;
                setChanged();
            }
        }
    }

    boolean valid(Entity e, DemThreat.TurretRules r) {
        if (!DemUnits.turretTarget(e, r)) return false;
        Vec3 at = e.position().add(0, e.getBbHeight() * 0.5, 0);
        if (at.distanceToSqr(muzzle()) > (double) range() * range()) return false;
        Vec3 from = muzzle().add(at.subtract(muzzle()).normalize().scale(0.7));
        return this.level.clip(new ClipContext(from, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS;
    }

    List<LivingEntity> inRange(DemThreat.TurretRules r) {
        return this.level.getEntitiesOfClass(LivingEntity.class, new AABB(this.worldPosition).inflate(range()), e -> valid(e, r));
    }

    /** The Beam Turret's pick: DEM's units first, then the nearest. */
    LivingEntity pick(DemThreat.TurretRules r) {
        Vec3 m = muzzle();
        return inRange(r).stream().min(Comparator.comparingInt((LivingEntity e) -> DemUnits.isDem(e) ? 0 : 1)
                .thenComparingDouble(e -> e.distanceToSqr(m))).orElse(null);
    }

    LivingEntity nearest(DemThreat.TurretRules r) {
        Vec3 m = muzzle();
        return inRange(r).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(m))).orElse(null);
    }

    void beamFire(DemThreat.TurretRules r) {
        if (!(this.level.getEntity(targetId) instanceof LivingEntity t) || !valid(t, r)) {
            setTarget(-1);
            return;
        }
        boolean territory = t instanceof BandersnatchEntity b && b.shield() > 0 || t instanceof AdeptusWizardEntity a && a.shield() > 0;
        float damage = DemThreat.beamDamage(territory, r) / 10.0F;
        Vec3 to = t.position().add(0, t.getBbHeight() * 0.5, 0);
        t.hurt(this.level.damageSources().magic(), damage);
        streak(muzzle(), to);
        this.level.playSound(null, this.worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.8F);
        fired(t);
    }

    void pulseFire(DemThreat.TurretRules r) {
        List<LivingEntity> all = inRange(r);
        if (all.isEmpty()) {
            setTarget(-1);
            return;
        }
        float damage = Math.max(0, r.pulseDamage()) / 10.0F;
        for (LivingEntity e : all) e.hurt(this.level.damageSources().magic(), damage);
        if (this.level instanceof ServerLevel sl) {
            Vec3 m = muzzle();
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * 2 * i / 48;
                sl.sendParticles(new DustParticleOptions(new org.joml.Vector3f(0.75F, 0.4F, 1.0F), 1.4F), m.x + Math.cos(a) * range(), m.y, m.z + Math.sin(a) * range(), 1, 0, 0.1, 0, 0);
            }
            sl.sendParticles(ParticleTypes.SONIC_BOOM, m.x, m.y + 0.2, m.z, 1, 0, 0, 0, 0);
        }
        this.level.playSound(null, this.worldPosition, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.BLOCKS, 0.6F, 1.8F);
        fired(all.get(0));
    }

    private void fired(LivingEntity t) {
        store -= cost();
        cooldown = fireTicks();
        lastFire = this.level.getGameTime();
        if (!t.isAlive()) kills++;
        setChanged();
        sync(true);
    }

    void streak(Vec3 from, Vec3 to) {
        if (!(this.level instanceof ServerLevel sl)) return;
        Vec3 d = to.subtract(from);
        int n = (int) Math.min(64, Math.max(2, d.length() * 3));
        DustParticleOptions dust = new DustParticleOptions(new org.joml.Vector3f(0.8F, 0.45F, 1.0F), 1.1F);
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.add(d.scale(i / (double) n));
            sl.sendParticles(dust, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        sl.sendParticles(ParticleTypes.END_ROD, to.x, to.y, to.z, 6, 0.2, 0.2, 0.2, 0.05);
    }

    void setTarget(int id) {
        if (id == targetId) return;
        targetId = id;
        sync(false);
    }

    private void setActive(boolean on) {
        BlockState st = this.level.getBlockState(this.worldPosition);
        if (st.getBlock() instanceof PowerMachineBlock && st.getValue(PowerMachineBlock.ACTIVE) != on) {
            this.level.setBlock(this.worldPosition, st.setValue(PowerMachineBlock.ACTIVE, on), 3);
        }
    }

    void sync(boolean fired) {
        if (!(this.level instanceof ServerLevel)) return;
        if (!fired && shownTarget == targetId) return;
        shownTarget = targetId;
        BlockState st = this.level.getBlockState(this.worldPosition);
        this.level.sendBlockUpdated(this.worldPosition, st, st, 3);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) PowerIndex.add(DemUnits.TURRETS, this.level, this.worldPosition);
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide()) PowerIndex.remove(DemUnits.TURRETS, this.level, this.worldPosition);
        super.setRemoved();
    }

    // ================================================================================================================ the window
    @Override
    public Kind kind() {
        return Kind.TURRET;
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(IN, 44, 20, false), new SlotSpec(OUT, 116, 20, true));
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        return slot == IN && ReiryokuContainerItem.isContainer(stack) && ReiryokuContainerItem.amount(stack) > 0;
    }

    @Override
    protected int status() {
        return status.ordinal();
    }

    /** 6-7 its Reiryoku, 8-9 what it holds, 10 range, 11 damage (tenths), 12 cost, 13 ticks between shots, 14 pulse, 15-16 on the conduits, 17 kills. */
    @Override
    protected int extra(int index) {
        DemThreat.TurretRules r = rules();
        return switch (index) {
            case 6 -> lo(store);
            case 7 -> hi(store);
            case 8 -> lo(r.buffer());
            case 9 -> hi(r.buffer());
            case 10 -> range();
            case 11 -> pulse() ? r.pulseDamage() : r.beamDamage();
            case 12 -> cost();
            case 13 -> fireTicks();
            case 14 -> pulse() ? 1 : 0;
            case 15 -> this.level == null ? 0 : lo(Math.min(Integer.MAX_VALUE, ReiryokuNet.available(this.level, this.worldPosition)));
            case 16 -> this.level == null ? 0 : hi(Math.min(Integer.MAX_VALUE, ReiryokuNet.available(this.level, this.worldPosition)));
            case 17 -> (int) Math.min(Short.MAX_VALUE, kills);
            default -> 0;
        };
    }

    // ================================================================================================================ saving and the players' games
    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("store", store);
        tag.putInt("target", targetId);
        tag.putLong("lastFire", lastFire);
        tag.putLong("kills", kills);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        store = tag.getInt("store");
        targetId = tag.contains("target") ? tag.getInt("target") : -1;
        lastFire = tag.contains("lastFire") ? tag.getLong("lastFire") : -1000;
        kills = tag.getLong("kills");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        save(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        load(tag, registries);
    }

    // ================================================================================================================ animations
    static final RawAnimation IDLE_RAW = RawAnimation.begin().thenLoop("animation.reiryoku_turret.idle");
    static final RawAnimation FIRE_RAW = RawAnimation.begin().thenPlay("animation.reiryoku_turret.fire");
    private AnimatableInstanceCache cache;
    private long playedFire = -1000;

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 5, state -> state.setAndContinue(IDLE_RAW)));
        controllers.add(new AnimationController<>(this, "fire", 0, state -> {
            if (this.level == null) return PlayState.STOP;
            long since = this.level.getGameTime() - lastFire;
            if (since >= 0 && since < 8) {
                if (playedFire != lastFire) {
                    playedFire = lastFire;
                    state.resetCurrentAnimation();
                }
                return state.setAndContinue(FIRE_RAW);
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
