package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Random;

/**
 * A cargo crate's 27 slots. Its cargo is picked (Salvage.roll, ShipLoot) the first time it's opened, from the world's seed and
 * the crate's position. It's locked while the nearest ship core's guard is up.
 */
public class CargoCrateBlockEntity extends BlockEntity {
    public static final int SLOTS = 27;

    final Crate items = new Crate();
    private boolean rolled, searched;
    private BlockPos core;

    public CargoCrateBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.CARGO_CRATE_BE.get(), pos, state);
    }

    public boolean rolled() { return rolled; }
    public Container container() { return items; }

    /** The ship core this crate belongs to (the nearest within the ship's reach), or null for none. */
    public ShipCoreBlockEntity core() {
        if (this.level == null) return null;
        if (!searched) {
            searched = true;
            core = null;
            double best = Double.MAX_VALUE;
            BlockPos at = this.worldPosition;
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-14, -4, -14), at.offset(14, 4, 14))) {
                if (this.level.getBlockEntity(p) instanceof ShipCoreBlockEntity) {
                    double d = p.distSqr(at);
                    if (d < best) {
                        best = d;
                        core = p.immutable();
                    }
                }
            }
            setChanged();
        }
        return core != null && this.level.getBlockEntity(core) instanceof ShipCoreBlockEntity c ? c : null;
    }

    /** Locked while its ship's guard is up. */
    public boolean locked() {
        ShipCoreBlockEntity c = core();
        return c != null && !c.unlocked();
    }

    /** Picks its cargo, once. */
    public void roll(ServerLevel level) {
        if (rolled) return;
        rolled = true;
        long seed = level.getSeed() ^ (this.worldPosition.asLong() * 0x9E3779B97F4A7C15L);
        boolean direct = level.getGameRules().getBoolean(DateALiveMod.DIRECT_BLUEPRINTS_RULE);
        List<String> techs = PrototypeResearch.enabled(level) ? Prototypes.techIds() : List.of();
        List<Salvage.Drop> drops = Salvage.roll(seed, DateALiveConfig.lootRules(), direct, techs, QualityItems.rules(), DateALiveConfig.restoreRules().autoScore());
        List<ItemStack> stacks = ShipLoot.items(drops, level.getSeed(), PrototypeResearch.codeRules(), (int) (seed ^ (seed >>> 32)));
        Random random = new Random(seed);
        for (ItemStack s : stacks) {
            int slot = random.nextInt(SLOTS);
            for (int tries = 0; tries < SLOTS && !items.getItem(slot).isEmpty(); tries++) slot = (slot + 1) % SLOTS;
            if (items.getItem(slot).isEmpty()) items.setItem(slot, s);
        }
        setChanged();
    }

    public void open(ServerPlayer p) {
        if (!(this.level instanceof ServerLevel level)) return;
        boolean first = !rolled;
        roll(level);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> ChestMenu.threeRows(id, inv, items), Component.literal("DEM Cargo Crate")));
        level.playSound(null, this.worldPosition, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.8F, 0.7F);
        if (first) ModAdvancements.award(p, "ship_loot");
    }

    /** Broken: what's in it falls out (its cargo picked first, if the guard's down). */
    public void spill() {
        if (!(this.level instanceof ServerLevel level)) return;
        if (!locked()) roll(level);
        Containers.dropContents(level, this.worldPosition, items);
    }

    /** The slots; open windows close when the player walks away. */
    final class Crate extends SimpleContainer {
        Crate() {
            super(SLOTS);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CargoCrateBlockEntity.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return Container.stillValidBlockEntity(CargoCrateBlockEntity.this, player);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items.getItems(), registries);
        tag.putBoolean("rolled", rolled);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        NonNullList<ItemStack> list = items.getItems();
        for (int i = 0; i < list.size(); i++) list.set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, list, registries);
        rolled = tag.getBoolean("rolled");
        searched = false;
    }
}
