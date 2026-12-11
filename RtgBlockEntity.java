package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * A Military RTG: an RTG Core (salvaged from a crashed DEM ship's isotopes) sealed in shielding. A small, steady output forever
 * (config [power.rtg] output): no fuel, no pipes, no heat. Made for outposts, perimeter pylons and orbital relays, not for a
 * base. With coreLifeHours above 0 the core runs down (what's left goes with it when it's broken: LIFE_KEY on the item).
 */
public class RtgBlockEntity extends PowerBlockEntity {
    public static final String LIFE_KEY = "datealive_rtg_life";

    /** Ticks of core left (-1: forever). */
    private long life = -1;
    private boolean awarded;

    public RtgBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.RTG_BE.get(), pos, state, rules().capacity(), 0, rules().capacity(), 0);
    }

    static Power.RtgRules rules() {
        return DateALiveConfig.rtgRules();
    }

    public long life() {
        return life;
    }

    /** Placed: a core that was running down carries on from where it was. */
    public void placedFrom(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        if (d != null && d.copyTag().contains(LIFE_KEY)) life = d.copyTag().getLong(LIFE_KEY);
        setChanged();
    }

    @Override
    protected void tick() {
        Power.RtgRules r = rules();
        if (r.coreLifeHours() > 0 && life < 0) life = r.coreLifeHours() * 72_000L;
        boolean spent = r.coreLifeHours() > 0 && life == 0;
        if (!spent) {
            energy.add(Math.max(0, r.output()));
            if (r.coreLifeHours() > 0) life--;
        }
        pushEnergy(r.pushRate());
        boolean on = !spent;
        if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != on) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, on), 3);
        if (!awarded && this.level.getGameTime() % 20 == 0) {
            var p = ownerPlayer();
            if (p != null) {
                ModAdvancements.award(p, "rtg");
                awarded = true;
            }
        }
        if (r.coreLifeHours() > 0 && this.level.getGameTime() % 200 == 0) setChanged();
    }

    @Override
    public IEnergyStorage energyFor(Direction side) {
        return energy;
    }

    @Override
    public String statusLine() {
        Power.RtgRules r = rules();
        String core = r.coreLifeHours() <= 0 ? "it never runs down" : life == 0 ? "§cthe core is spent" : "core: " + Math.max(1, life / 72_000L) + " h left";
        return "§a[Military RTG] §f" + (life == 0 && r.coreLifeHours() > 0 ? 0 : r.output()) + " FE/t, " + core + "§7. Holds " + String.format("%,d", energy.getEnergyStored()) + " FE.";
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("life", life);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        life = tag.contains("life") ? tag.getLong("life") : -1;
    }
}
