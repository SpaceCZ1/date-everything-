package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A fissure's Reiryoku: what it held when last touched, its capacity (rolled when it first loads, from the config), and when.
 * It refills by the day whether its chunk is loaded or not (Reiryoku.Fissure works it out); gamerule fissureRecharge false stops
 * that. Its block glows by how full it is.
 */
public class SpacequakeFissureBlockEntity extends BlockEntity {
    private int stored, capacity;
    private long last;

    public SpacequakeFissureBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.SPACEQUAKE_FISSURE_BE.get(), pos, state);
    }

    /** What it gets back a day in this world (0 with gamerule fissureRecharge off). */
    int perDay() {
        if (this.level == null) return 0;
        boolean on = this.level.getGameRules().getBoolean(DateALiveMod.FISSURE_RECHARGE_RULE);
        return on ? DateALiveConfig.reiryokuRules().fissures().rechargePerDay() : 0;
    }

    long now() {
        return this.level == null ? 0 : this.level.getGameTime();
    }

    /** A new fissure: its capacity rolled, and full. */
    void init() {
        if (capacity > 0 || this.level == null || this.level.isClientSide()) return;
        capacity = Reiryoku.rollCapacity(this.level.getRandom().nextInt(), DateALiveConfig.reiryokuRules().fissures());
        stored = capacity;
        last = now();
        setChanged();
    }

    public Reiryoku.Fissure state() {
        init();
        return new Reiryoku.Fissure(stored, capacity, last);
    }

    public int charge() {
        return state().charge(now(), perDay());
    }

    public int capacity() {
        init();
        return capacity;
    }

    public long ticksToFull() {
        return state().ticksToFull(now(), perDay());
    }

    /** Draws up to {@code amount}; returns what it gave. */
    public int take(int amount) {
        if (amount <= 0) return 0;
        long now = now();
        int perDay = perDay();
        Reiryoku.Fissure before = state().settle(now, perDay), after = before.take(now, perDay, amount);
        stored = after.stored();
        last = after.last();
        setChanged();
        updateGlow();
        return before.stored() - after.stored();
    }

    /** Sets it (commands, tests). */
    public void set(int amount, int cap) {
        capacity = Math.max(1, cap);
        stored = Math.max(0, Math.min(amount, capacity));
        last = now();
        setChanged();
        updateGlow();
    }

    /** The block's glow, by how full it is now. */
    void updateGlow() {
        if (this.level == null || this.level.isClientSide()) return;
        BlockState st = this.level.getBlockState(this.worldPosition);
        if (!(st.getBlock() instanceof SpacequakeFissureBlock)) return;
        int glow = Reiryoku.glow(charge(), capacity());
        if (st.getValue(SpacequakeFissureBlock.GLOW) != glow) this.level.setBlock(this.worldPosition, st.setValue(SpacequakeFissureBlock.GLOW, glow), 3);
    }

    /** The recharge rate it was last ticked at (-1: not yet). Not saved. */
    private int rate = -1;

    /**
     * Every 2 seconds: its glow catches up with its recharge. If the rate changed (gamerule fissureRecharge, or the config), what it
     * earned so far is counted at the old rate, so turning the rule off keeps what it had and turning it back on doesn't hand it the
     * time that passed meanwhile (while it was loaded, at least).
     */
    public void tick() {
        if (this.level == null || this.level.isClientSide()) return;
        if (this.level.getGameTime() % 40 != 0) return;
        int current = perDay();
        if (capacity > 0 && rate >= 0 && current != rate) {
            Reiryoku.Fissure s = state().settle(now(), rate);
            stored = s.stored();
            last = s.last();
            setChanged();
        }
        rate = current;
        updateGlow();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) {
            init();
            FissureIndex.add(this.level, this.worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        FissureIndex.remove(this.level, this.worldPosition);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        FissureIndex.remove(this.level, this.worldPosition);
        super.onChunkUnloaded();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("reiryoku", stored);
        tag.putInt("capacity", capacity);
        tag.putLong("last", last);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stored = tag.getInt("reiryoku");
        capacity = tag.getInt("capacity");
        last = tag.getLong("last");
    }
}
