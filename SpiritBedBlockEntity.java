package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * A Spirit Bed's memory: whose bed it is, who lives here, how far she may wander, and the latest scan of her area
 * (redone every 10 seconds while someone lives here; her jobs work from it).
 */
public class SpiritBedBlockEntity extends BlockEntity {
    private static final int SCAN_TICKS = 200;

    private UUID owner;
    private UUID spirit;
    private String spiritName = "";
    private int radius = SpiritJobs.DEFAULT_RADIUS;
    private SpiritWork.Scan scan = SpiritWork.Scan.EMPTY;
    private long nextScan;

    public SpiritBedBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.SPIRIT_BED_BE.get(), pos, state);
    }

    public UUID owner() { return owner; }
    public UUID spirit() { return spirit; }
    public String spiritName() { return spiritName; }
    public int radius() { return radius; }
    public SpiritWork.Scan scan() { return scan; }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public void setRadius(int r) {
        this.radius = SpiritJobs.clampRadius(r);
        setChanged();
    }

    /** Who lives here now (null: nobody). */
    public void assign(LivingEntity she) {
        this.spirit = she == null ? null : she.getUUID();
        this.spiritName = she == null ? "" : SpiritPersona.name(she);
        this.scan = SpiritWork.Scan.EMPTY;
        this.nextScan = 0;
        setChanged();
    }

    public void rescanSoon() {
        nextScan = 0;
    }

    public void tick() {
        if (!(this.level instanceof ServerLevel sl) || spirit == null) return;
        long now = sl.getGameTime();
        if (now < nextScan) return;
        nextScan = now + SCAN_TICKS;
        scan = SpiritWork.scan(sl, this.worldPosition, radius);
        LivingEntity she = sl.getEntity(spirit) instanceof LivingEntity l && l.isAlive() ? l : null;
        if (she == null) return;
        if (!this.worldPosition.equals(SpiritHome.bed(she)) || !SpiritHome.hasHome(she)) {
            assign(null);                                     // she moved to another bed (or out)
            return;
        }
        // the owner's choices in the journal win; then the scan tells the journal what each job can do here
        if (owner != null && sl.getServer() != null) {
            JournalEntry entry = SpiritJournal.get(sl.getServer()).find(owner, spirit);
            if (entry != null) she.getPersistentData().putString(SpiritHome.JOBS_OFF, String.join(",", entry.jobsOff));
        }
        spiritName = SpiritPersona.name(she);
        SpiritHome.storeJobInfo(she, scan.census());
        if (owner != null && sl.getServer() != null) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(owner);
            if (p != null) JournalService.record(p, she, null);
        }
    }

    /** The bed was broken: she moves out. */
    public void removed() {
        if (!(this.level instanceof ServerLevel sl) || spirit == null) return;
        if (sl.getEntity(spirit) instanceof LivingEntity she && this.worldPosition.equals(SpiritHome.bed(she))) SpiritHome.moveOut(she);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) tag.putString("owner", owner.toString());
        if (spirit != null) tag.putString("spirit", spirit.toString());
        tag.putString("spiritName", spiritName);
        tag.putInt("radius", radius);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = uuid(tag.getString("owner"));
        spirit = uuid(tag.getString("spirit"));
        spiritName = tag.getString("spiritName");
        radius = tag.contains("radius") ? SpiritJobs.clampRadius(tag.getInt("radius")) : SpiritJobs.DEFAULT_RADIUS;
    }

    private static UUID uuid(String s) {
        try {
            return s == null || s.isEmpty() ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
