package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * A Base Core: it marks its owner's base (one each; placing another moves it). While its owner is within reach of it, DEM's
 * strike teams come here (and fight the turrets and shields around it) instead of hunting them in the field. DEM's strikes wear
 * its integrity down; it mends once it hasn't been hit for a while. Breached, it goes offline for a while (it isn't a base
 * then), and DEM take Reiryoku stored near it. Its window shows the owner's Threat and how a raid stands.
 */
public class BaseCoreBlockEntity extends PowerBlockEntity {
    public enum Status { QUIET, INBOUND, UNDER_ATTACK, OFFLINE, INACTIVE, NO_OWNER }

    private int integrity = -1;
    private long lastHit;

    public BaseCoreBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.BASE_CORE_BE.get(), pos, state, 0, 0, 0, 0);
    }

    static DemThreat.BaseRules rules() {
        return DateALiveConfig.baseRules();
    }

    public int integrity() {
        int max = Math.max(1, rules().integrity());
        if (integrity < 0) integrity = max;
        return Math.min(integrity, max);
    }

    public int maxIntegrity() {
        return Math.max(1, rules().integrity());
    }

    /** A DEM strike. */
    public void hit(int damage) {
        if (damage <= 0 || this.level == null) return;
        integrity = Math.max(0, integrity() - damage);
        lastHit = this.level.getGameTime();
        setChanged();
        if (this.level instanceof ServerLevel sl && sl.getGameTime() % 2 == 0) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5,
                    8, 0.4, 0.4, 0.4, 0.15);
            sl.playSound(null, this.worldPosition, SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.BLOCKS, 0.7F, 1.4F);
        }
    }

    /** DEM got in. */
    public void breached() {
        integrity = 0;
        if (this.level != null) lastHit = this.level.getGameTime();
        setChanged();
        if (this.level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5,
                    30, 0.5, 0.5, 0.5, 0.05);
            sl.playSound(null, this.worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.5F, 0.5F);
        }
    }

    /** Placed: it's now its owner's base (an older one stops being it). */
    @Override
    public void placed(LivingEntity by) {
        if (!(by instanceof ServerPlayer p) || !(this.level instanceof ServerLevel sl)) return;
        setOwner(p.getUUID());
        claim(p);
    }

    /** Makes it its owner's base. */
    void claim(ServerPlayer p) {
        if (!(this.level instanceof ServerLevel sl)) return;
        DemThreatData data = DemThreatData.get(sl.getServer());
        DemThreatData.Base old = data.base(p.getUUID());
        long offline = old != null && old.pos().equals(this.worldPosition) ? old.offlineUntil() : 0;
        data.setBase(p.getUUID(), new DemThreatData.Base(sl.dimension().location().toString(), this.worldPosition.immutable(), offline));
        p.displayClientMessage(Component.literal("§dThis is your Base Core now. §7While you're within " + DateALiveConfig.raidRules().baseRadius()
                + " blocks of it, DEM's strike teams come here."), false);
        DemRaidService.sync(p, true);
    }

    /** Whether it's its owner's base (the one they placed last). */
    public boolean active() {
        if (owner == null || !(this.level instanceof ServerLevel sl)) return false;
        DemThreatData.Base b = DemThreatData.get(sl.getServer()).base(owner);
        return b != null && b.pos().equals(this.worldPosition) && b.dimension().equals(sl.dimension().location().toString());
    }

    long offlineUntil() {
        if (owner == null || !(this.level instanceof ServerLevel sl)) return 0;
        DemThreatData.Base b = DemThreatData.get(sl.getServer()).base(owner);
        return b != null && b.pos().equals(this.worldPosition) ? b.offlineUntil() : 0;
    }

    public Status state() {
        if (owner == null) return Status.NO_OWNER;
        if (!active()) return Status.INACTIVE;
        long now = this.level == null ? 0 : this.level.getGameTime();
        if (now < offlineUntil()) return Status.OFFLINE;
        DemRaidService.Raid raid = DemRaidService.raidOf(owner);
        if (raid != null && raid.target == DemThreat.Target.BASE && raid.point.equals(this.worldPosition)) {
            return raid.started() ? Status.UNDER_ATTACK : Status.INBOUND;
        }
        return Status.QUIET;
    }

    @Override
    protected void tick() {
        if (this.level == null || this.level.getGameTime() % 20 != 0) return;
        long now = this.level.getGameTime();
        int max = maxIntegrity();
        if (integrity() <= 0 && now >= offlineUntil() && now - lastHit > 20) integrity = Math.max(1, max / 4);   // back online
        int since = (int) Math.min(Integer.MAX_VALUE, (now - lastHit) / 20);
        int next = DemThreat.coreRegen(integrity(), max, since, rules());
        if (next != integrity) {
            integrity = next;
            setChanged();
        }
        Status s = state();
        setActive(s == Status.QUIET || s == Status.INBOUND || s == Status.UNDER_ATTACK);
    }

    private void setActive(boolean on) {
        BlockState st = this.level.getBlockState(this.worldPosition);
        if (st.getBlock() instanceof PowerMachineBlock && st.getValue(PowerMachineBlock.ACTIVE) != on) {
            this.level.setBlock(this.worldPosition, st.setValue(PowerMachineBlock.ACTIVE, on), 3);
        }
    }

    @Override
    public void broken(Level level, BlockPos pos) {
        super.broken(level, pos);
        if (owner != null && active() && level instanceof ServerLevel sl) DemThreatData.get(sl.getServer()).setBase(owner, null);
    }

    // ================================================================================================================ the window
    @Override
    public Kind kind() {
        return Kind.BASE_CORE;
    }

    /** "Make this my base": its owner, on one that isn't. */
    @Override
    public boolean button(ServerPlayer player, int id) {
        if (id != 0 || !player.getUUID().equals(owner) || active()) return false;
        claim(player);
        return true;
    }

    @Override
    protected int status() {
        return state().ordinal();
    }

    /**
     * 6 integrity, 7 its max, 8 the owner's Threat, 9 their stars, 10 seconds to a raid's first drop, 11 units left, 12-13 seconds
     * offline, 14 Territory Shields near it, 15 turrets near it.
     */
    @Override
    protected int extra(int index) {
        ServerPlayer o = ownerPlayer();
        DemRaidService.Raid raid = owner == null ? null : DemRaidService.raidOf(owner);
        long now = this.level == null ? 0 : this.level.getGameTime();
        return switch (index) {
            case 6 -> integrity();
            case 7 -> maxIntegrity();
            case 8 -> o == null ? 0 : DemRaidService.threatOf(o);
            case 9 -> o == null ? 0 : DemRaidService.starsOf(o);
            case 10 -> raid != null && !raid.started() ? (int) Math.max(0, (raid.startAt - now + 19) / 20) : 0;
            case 11 -> o == null || raid == null || !raid.started() ? 0 : DemRaidService.snapshot(o).left();
            case 12 -> lo(Math.max(0, (offlineUntil() - now + 19) / 20));
            case 13 -> hi(Math.max(0, (offlineUntil() - now + 19) / 20));
            case 14 -> this.level == null ? 0 : PowerIndex.near(DemUnits.SHIELDS, this.level, this.worldPosition, DemThreat.ShieldRules.DEFAULT.maxRadius() + 1).size();
            case 15 -> this.level == null ? 0 : PowerIndex.near(DemUnits.TURRETS, this.level, this.worldPosition, 32).size();
            default -> 0;
        };
    }

    // ================================================================================================================ saving
    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("integrity", integrity());
        tag.putLong("lastHit", lastHit);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        integrity = tag.contains("integrity") ? tag.getInt("integrity") : -1;
        lastHit = tag.getLong("lastHit");
    }

    public UUID ownerId() {
        return owner;
    }
}
