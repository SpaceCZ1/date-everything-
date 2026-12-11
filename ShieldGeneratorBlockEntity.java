package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Territory Shield: a dome of Realizer light around the generator, held up by FE. While it's up, DEM's units (and the AST
 * and other monsters, by the config) are thrown back out of it, their shots die on it, and what they strike from outside hits
 * the dome instead of what's in it. Each of those costs it strength; it wins strength back with FE. At none it falls, and takes a
 * while to come back up. Two Territory Amplifiers make it stronger; the window sets its radius (a bigger dome costs more).
 */
public class ShieldGeneratorBlockEntity extends PowerBlockEntity {
    public enum Status {
        UP("§aUp"), CHARGING("§eCharging"), REBOOTING("§cDown: rebooting"), NO_POWER("§cNo power"), OFF("§7Off");

        public final String text;

        Status(String text) {
            this.text = text;
        }

        public static Status of(int i) {
            return i >= 0 && i < values().length ? values()[i] : OFF;
        }
    }

    public static final int AMP_A = 0, AMP_B = 1;

    private int radius = -1, strength;
    private boolean on = true;
    private long rebootUntil, lastHit;
    private Status status = Status.CHARGING;
    private int shownRadius = -1, shownPercent = -1;
    private Status shownStatus;
    private boolean noticed;
    /** When each unit was last thrown out (one throw a second costs it). */
    private final Map<Integer, Long> thrown = new HashMap<>();

    public ShieldGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.TERRITORY_SHIELD_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, 2);
    }

    static DemThreat.ShieldRules rules() {
        return DateALiveConfig.shieldRules();
    }

    public int radius() {
        if (radius < 0) radius = DemThreat.shieldRadius(rules().radius(), rules());
        return radius;
    }

    public int strength() { return strength; }
    public Status shieldStatus() { return status; }
    public boolean up() { return status == Status.UP; }
    public long lastHit() { return lastHit; }

    public int amplifiers() {
        int n = 0;
        for (int i = 0; i < 2; i++) if (inventory.getStackInSlot(i).is(DateALiveMod.TERRITORY_AMPLIFIER.get())) n++;
        return n;
    }

    public int maxStrength() {
        return DemThreat.shieldStrength(amplifiers(), rules());
    }

    public Vec3 center() {
        return Vec3.atCenterOf(this.worldPosition);
    }

    public boolean inside(Vec3 at) {
        Vec3 d = at.subtract(center());
        return DemThreat.inside(d.x, d.y, d.z, radius());
    }

    /** Where a line from outside to the middle meets the dome. */
    public Vec3 surfacePoint(Vec3 from) {
        Vec3 d = from.subtract(center());
        if (d.lengthSqr() < 1.0E-6) return center().add(0, radius(), 0);
        return center().add(d.normalize().scale(radius()));
    }

    /** The shield that's up over {@code point}, with {@code from} outside it (null: none). */
    public static ShieldGeneratorBlockEntity covering(Level level, BlockPos point, Vec3 from) {
        Vec3 p = Vec3.atCenterOf(point);
        for (BlockPos at : PowerIndex.near(DemUnits.SHIELDS, level, point, rules().maxRadius() + 1)) {
            if (level.getBlockEntity(at) instanceof ShieldGeneratorBlockEntity s && s.up() && s.inside(p) && !s.inside(from)) return s;
        }
        return null;
    }

    /** Damage it stops (a strike, a shot, a unit thrown back). */
    public void absorb(int damage, Entity by) {
        if (!up() || damage <= 0 || this.level == null) return;
        strength = Math.max(0, strength - damage);
        lastHit = this.level.getGameTime();
        setChanged();
        if (!noticed) {
            ServerPlayer o = ownerPlayer();
            if (o != null) {
                ModAdvancements.award(o, "dem_territory_shield");
                noticed = true;
            }
        }
        if (strength <= 0) collapse();
        else sync(false);
    }

    void collapse() {
        if (this.level == null) return;
        strength = 0;
        rebootUntil = this.level.getGameTime() + Math.max(0, rules().rebootSeconds()) * 20L;
        status = Status.REBOOTING;
        this.level.playSound(null, this.worldPosition, SoundEvents.SHIELD_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
        this.level.playSound(null, this.worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.5F, 0.7F);
        if (this.level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, center().x, center().y + 1, center().z, 60, radius() * 0.4, radius() * 0.3, radius() * 0.4, 0.3);
        }
        tell("§c[Territory Shield] Down! Back up in " + rules().rebootSeconds() + "s.", false);
        sync(true);
    }

    @Override
    protected void tick() {
        if (this.level == null) return;
        long now = this.level.getGameTime();
        DemThreat.ShieldRules r = rules();
        radius = DemThreat.shieldRadius(radius(), r);
        int max = maxStrength();
        if (strength > max) strength = max;
        int upkeep = DemThreat.shieldUpkeep(radius, r);
        if (!on) status = Status.OFF;
        else if (now < rebootUntil) status = Status.REBOOTING;
        else if (energy.getEnergyStored() < upkeep) status = Status.NO_POWER;
        else {
            energy.use(upkeep);
            status = strength > 0 ? Status.UP : Status.CHARGING;
        }
        if (now % 20 == 0 && (status == Status.UP || status == Status.CHARGING)) {
            int[] regen = DemThreat.shieldRegen(strength, max, energy.getEnergyStored(), r);
            if (regen[0] > 0) {
                strength += regen[0];
                energy.use(regen[1]);
                setChanged();
            }
            if (status == Status.CHARGING && strength > 0) status = Status.UP;
            thrown.values().removeIf(t -> now - t > 40);
        }
        if (status == Status.UP) {
            stopShots();
            if (now % 2 == 0) keepOut(now);
        }
        setActive(status == Status.UP);
        sync(false);
    }

    /** DEM's units (and whoever else it keeps out) inside are thrown back out. */
    void keepOut(long now) {
        DemThreat.ShieldRules r = rules();
        double rad = radius();
        Vec3 c = center();
        List<LivingEntity> in = this.level.getEntitiesOfClass(LivingEntity.class, new AABB(this.worldPosition).inflate(rad + 1),
                e -> DemUnits.shieldKeepsOut(e, r) && inside(e.position()));
        for (LivingEntity e : in) {
            Vec3 d = e.position().subtract(c);
            double[] to = DemThreat.pushOut(d.x, d.y, d.z, rad);
            e.teleportTo(c.x + to[0], Math.max(c.y + to[1], this.level.getMinBuildHeight() + 1), c.z + to[2]);
            Vec3 out = new Vec3(to[0], to[1], to[2]).normalize().scale(0.6);
            e.setDeltaMovement(out.x, Math.max(0.2, out.y), out.z);
            e.hurtMarked = true;
            Long last = thrown.get(e.getId());
            if (last == null || now - last >= 20) {
                thrown.put(e.getId(), now);
                absorb(Math.max(0, r.pushCost()), e);
                if (this.level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1, e.getZ(), 8, 0.4, 0.5, 0.4, 0.1);
                if (!up()) return;
            }
        }
    }

    /** Shots fired from outside by those it keeps out die on the dome. */
    void stopShots() {
        DemThreat.ShieldRules r = rules();
        double rad = radius();
        List<Projectile> shots = this.level.getEntitiesOfClass(Projectile.class, new AABB(this.worldPosition).inflate(rad + 4),
                p -> p.isAlive() && inside(p.position()) && DemUnits.shieldStopsShot(p.getOwner(), r) && !inside(p.getOwner().position()));
        for (Projectile p : shots) {
            int cost = p instanceof AstLaserEntity laser ? Math.max(1, Math.round(laser.damage)) : 4;
            if (this.level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY(), p.getZ(), 6, 0.2, 0.2, 0.2, 0.1);
            p.discard();
            absorb(cost, p.getOwner());
            if (!up()) return;
        }
    }

    private void setActive(boolean lit) {
        BlockState st = this.level.getBlockState(this.worldPosition);
        if (st.getBlock() instanceof PowerMachineBlock && st.getValue(PowerMachineBlock.ACTIVE) != lit) {
            this.level.setBlock(this.worldPosition, st.setValue(PowerMachineBlock.ACTIVE, lit), 3);
        }
    }

    /** Tells the players' games how the dome looks, when that changed (its radius, whether it's up, its strength in tens). */
    void sync(boolean force) {
        if (!(this.level instanceof ServerLevel)) return;
        int percent = strength * 10 / Math.max(1, maxStrength());
        if (!force && shownRadius == radius() && shownStatus == status && shownPercent == percent) return;
        shownRadius = radius();
        shownStatus = status;
        shownPercent = percent;
        BlockState st = this.level.getBlockState(this.worldPosition);
        this.level.sendBlockUpdated(this.worldPosition, st, st, 3);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) PowerIndex.add(DemUnits.SHIELDS, this.level, this.worldPosition);
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide()) PowerIndex.remove(DemUnits.SHIELDS, this.level, this.worldPosition);
        super.setRemoved();
    }

    // ================================================================================================================ the window
    @Override
    public Kind kind() {
        return Kind.SHIELD;
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(AMP_A, 134, 20, false), new SlotSpec(AMP_B, 152, 20, false));
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        return stack.is(DateALiveMod.TERRITORY_AMPLIFIER.get());
    }

    /** 0: smaller, 1: bigger (by 2), 2: on or off. */
    @Override
    public boolean button(ServerPlayer player, int id) {
        DemThreat.ShieldRules r = rules();
        switch (id) {
            case 0 -> radius = DemThreat.shieldRadius(radius() - 2, r);
            case 1 -> radius = DemThreat.shieldRadius(radius() + 2, r);
            case 2 -> on = !on;
            default -> {
                return false;
            }
        }
        setChanged();
        sync(true);
        return true;
    }

    @Override
    protected int status() {
        return status.ordinal();
    }

    /** 6-7 strength, 8-9 its max, 10 radius, 11 upkeep FE/t, 12 seconds to reboot, 13 amplifiers, 14 on. */
    @Override
    protected int extra(int index) {
        long now = this.level == null ? 0 : this.level.getGameTime();
        return switch (index) {
            case 6 -> lo(strength);
            case 7 -> hi(strength);
            case 8 -> lo(maxStrength());
            case 9 -> hi(maxStrength());
            case 10 -> radius();
            case 11 -> DemThreat.shieldUpkeep(radius(), rules());
            case 12 -> (int) Math.max(0, (rebootUntil - now + 19) / 20);
            case 13 -> amplifiers();
            case 14 -> on ? 1 : 0;
            default -> 0;
        };
    }

    // ================================================================================================================ saving and the players' games
    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("radius", radius());
        tag.putInt("strength", strength);
        tag.putBoolean("on", on);
        tag.putLong("rebootUntil", rebootUntil);
        tag.putLong("lastHit", lastHit);
        tag.putInt("status", status.ordinal());
        tag.putInt("max", maxStrength());
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        radius = tag.contains("radius") ? tag.getInt("radius") : -1;
        strength = tag.getInt("strength");
        on = !tag.contains("on") || tag.getBoolean("on");
        rebootUntil = tag.getLong("rebootUntil");
        lastHit = tag.getLong("lastHit");
        status = Status.of(tag.contains("status") ? tag.getInt("status") : Status.CHARGING.ordinal());
        clientMax = tag.getInt("max");
    }

    /** The strength it can hold, as the server last said (the dome's look). */
    private int clientMax;

    public float shownStrength() {
        return clientMax <= 0 ? 0F : Math.min(1F, strength / (float) clientMax);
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
}
