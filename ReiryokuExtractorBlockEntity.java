package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.UUID;

/**
 * The Fissure Extractor. It sits on a fissure with 8 Extractor Casings around the fissure (Reiryoku.CASINGS), and draws the
 * fissure's Reiryoku into Reiryoku Containers: one from its input slot at a time, filled, then into its output slot (full ones
 * stack). It runs on power (config [extractor]; 0 = none needed). Hoppers can put containers in and take full ones out.
 * Reiryoku Conduits beside it draw straight from its fissure too (config [dem.conduits]), at its rate and on its power. What it
 * harvests raises its owner's DEM Threat, and it's an outpost a strike team can go for.
 */
public class ReiryokuExtractorBlockEntity extends BlockEntity implements ReiryokuNode {
    public static final int IN = 0, OUT = 1, SLOTS = 2, DATA_COUNT = 16;

    public final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == IN && ReiryokuContainerItem.isContainer(stack) && !full(stack);
        }
    };

    public final FormulaLabConsoleBlockEntity.LabEnergy energy;

    /** The container being filled: its Reiryoku (-1: none), and what it holds at most. */
    private int filling = -1, fillingMax;
    private int carry;
    private int missing = Reiryoku.CASINGS.length;
    private boolean hasFissure, checked;
    private Reiryoku.ExtractorStatus status = Reiryoku.ExtractorStatus.NO_FISSURE;
    private UUID owner;
    /** What conduits drew this second (they get the Extractor's rate a second, apart from the containers). */
    private long conduitSecond = -1;
    private int conduitGiven;

    public ReiryokuExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.REIRYOKU_EXTRACTOR_BE.get(), pos, state);
        Reiryoku.ExtractorRules r = DateALiveConfig.reiryokuRules().extractor();
        this.energy = new FormulaLabConsoleBlockEntity.LabEnergy(r.energyCapacity(), r.maxInput(), this::setChanged);
    }

    static Reiryoku.Rules rules() {
        return DateALiveConfig.reiryokuRules();
    }

    static boolean full(ItemStack s) {
        return ReiryokuContainerItem.amount(s) >= rules().containerCapacity();
    }

    public Reiryoku.ExtractorStatus status() { return status; }
    public int filling() { return filling; }
    public int missingCasings() { return missing; }
    public void setOwner(UUID who) { this.owner = who; setChanged(); }
    public UUID owner() { return owner; }

    /** The power of the Extractor a casing at {@code casing} belongs to (cables can plug into the casings), or null. */
    public static net.neoforged.neoforge.energy.IEnergyStorage energyFor(Level level, BlockPos casing) {
        for (int[] c : Reiryoku.CASINGS) {
            BlockPos fissure = casing.offset(-c[0], 0, -c[1]);
            if (!level.isLoaded(fissure)) continue;
            if (level.getBlockEntity(fissure.above()) instanceof ReiryokuExtractorBlockEntity be && level.getBlockEntity(fissure) instanceof SpacequakeFissureBlockEntity) {
                return be.energy;
            }
        }
        return null;
    }

    /** The fissure under it, if there is one. */
    public SpacequakeFissureBlockEntity fissure() {
        return this.level != null && this.level.getBlockEntity(this.worldPosition.below()) instanceof SpacequakeFissureBlockEntity f ? f : null;
    }

    // ================================================================================================================ the machine
    /** Checks the fissure and the casings now; returns how many casings are missing. */
    public int refreshShape() {
        checked = true;
        if (this.level == null) return missing;
        hasFissure = fissure() != null;
        int m = 0;
        BlockPos f = this.worldPosition.below();
        for (int[] c : Reiryoku.CASINGS) {
            if (!this.level.getBlockState(f.offset(c[0], 0, c[1])).is(DateALiveMod.EXTRACTOR_CASING.get())) m++;
        }
        missing = m;
        return m;
    }

    /** The casing spots that are wrong (for the particles), as positions. */
    public java.util.List<BlockPos> wrongSpots() {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        if (this.level == null) return out;
        BlockPos f = this.worldPosition.below();
        for (int[] c : Reiryoku.CASINGS) {
            BlockPos at = f.offset(c[0], 0, c[1]);
            if (!this.level.getBlockState(at).is(DateALiveMod.EXTRACTOR_CASING.get())) out.add(at);
        }
        return out;
    }

    /** Whether a full container could go into the output slot. */
    boolean outputRoom() {
        ItemStack out = inventory.getStackInSlot(OUT);
        if (out.isEmpty()) return true;
        int cap = rules().containerCapacity();
        ItemStack full = ReiryokuContainerItem.of(DateALiveMod.REIRYOKU_CONTAINER_ITEM.get(), cap, cap);
        return ItemStack.isSameItemSameComponents(out, full) && out.getCount() < out.getMaxStackSize();
    }

    public Reiryoku.ExtractorStatus computeStatus() {
        SpacequakeFissureBlockEntity f = fissure();
        int fe = rules().extractor().fePerTick();
        status = Reiryoku.status(f != null, missing, filling >= 0, !inventory.getStackInSlot(IN).isEmpty(), outputRoom(), f == null ? 0 : f.charge(),
                energy.getEnergyStored(), fe);
        return status;
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide()) return;
        if (!checked || this.level.getGameTime() % 20 == 0) refreshShape();
        Reiryoku.Rules r = rules();
        if (filling < 0 && hasFissure && missing == 0 && outputRoom() && !inventory.getStackInSlot(IN).isEmpty()) {
            ItemStack next = inventory.extractItem(IN, 1, false);               // the next container starts
            filling = Math.min(ReiryokuContainerItem.amount(next), r.containerCapacity());
            fillingMax = r.containerCapacity();
            setChanged();
        }
        computeStatus();
        if (status.working()) {
            int[] step = Reiryoku.step(carry, r.extractor().perSecond());
            carry = step[1];
            int want = Math.min(step[0], fillingMax - filling);
            int got = want > 0 ? fissure().take(want) : 0;
            filling += got;
            if (got > 0) energy.use(r.extractor().fePerTick());
            if (got > 0) DemRaidService.harvested(this.level, this.worldPosition, owner, got);
            if (filling >= fillingMax) finishContainer();
            if (got > 0 && this.level.getGameTime() % 10 == 0 && this.level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.2, this.worldPosition.getZ() + 0.5,
                        4, 0.3, 0.1, 0.3, 0.02);
            }
            setChanged();
        }
        setActive(status.working());
    }

    private void finishContainer() {
        int cap = fillingMax;
        ItemStack full = ReiryokuContainerItem.of(DateALiveMod.REIRYOKU_CONTAINER_ITEM.get(), cap, cap);
        ItemStack out = inventory.getStackInSlot(OUT);
        if (out.isEmpty()) inventory.setStackInSlot(OUT, full);
        else inventory.setStackInSlot(OUT, out.copyWithCount(out.getCount() + 1));
        filling = -1;
        if (this.level != null) this.level.playSound(null, this.worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.2F);
        ServerPlayer p = owner == null || this.level == null || this.level.getServer() == null ? null : this.level.getServer().getPlayerList().getPlayer(owner);
        if (p != null) ModAdvancements.award(p, "fissure_extractor");
        computeStatus();
    }

    private void setActive(boolean on) {
        if (this.level == null) return;
        BlockState st = this.level.getBlockState(this.worldPosition);
        if (st.getBlock() instanceof ReiryokuExtractorBlock && st.getValue(ReiryokuExtractorBlock.ACTIVE) != on) {
            this.level.setBlock(this.worldPosition, st.setValue(ReiryokuExtractorBlock.ACTIVE, on), 3);
        }
    }

    /** Broken: the containers spill out, the one being filled with what it has. */
    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s.copy());
                inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
        if (filling >= 0) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    ReiryokuContainerItem.of(DateALiveMod.REIRYOKU_CONTAINER_ITEM.get(), filling, fillingMax));
            filling = -1;
        }
    }

    // ================================================================================================================ the window's numbers
    /** 0-1 power, 2-3 its capacity, 4-5 the fissure's Reiryoku, 6-7 its capacity, 8-9 the container being filled (+1; 0 none),
     *  10 and 15 what a container holds, 11 status, 12 casings missing, 13-14 seconds until the fissure is full (-1 never: 0xFFFFFFFF).
     *  The game sends each as a short, hence the halves. */
    public final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            SpacequakeFissureBlockEntity f = fissure();
            int charge = f == null ? 0 : f.charge(), cap = f == null ? 0 : f.capacity();
            long toFull = f == null ? 0 : f.ticksToFull();
            int secs = toFull < 0 ? -1 : (int) Math.min(Integer.MAX_VALUE, (toFull + 19) / 20);
            int fill = filling + 1, holds = fillingMax > 0 ? fillingMax : rules().containerCapacity();
            return switch (index) {
                case 0 -> energy.getEnergyStored() & 0xFFFF;
                case 1 -> energy.getEnergyStored() >>> 16;
                case 2 -> energy.getMaxEnergyStored() & 0xFFFF;
                case 3 -> energy.getMaxEnergyStored() >>> 16;
                case 4 -> charge & 0xFFFF;
                case 5 -> charge >>> 16;
                case 6 -> cap & 0xFFFF;
                case 7 -> cap >>> 16;
                case 8 -> fill & 0xFFFF;
                case 9 -> fill >>> 16;
                case 10 -> holds & 0xFFFF;
                case 11 -> status.ordinal();
                case 12 -> missing;
                case 13 -> secs & 0xFFFF;
                case 14 -> secs >>> 16;
                case 15 -> holds >>> 16;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) { }

        @Override
        public int getCount() { return DATA_COUNT; }
    };

    /** Hoppers and pipes: containers in (any side), full ones out. */
    public final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() { return SLOTS; }

        @Override
        public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == IN ? inventory.insertItem(IN, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUT ? inventory.extractItem(OUT, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return slot == IN && inventory.isItemValid(IN, stack); }
    };

    // ================================================================================================================ conduits
    /** FE each Reiryoku drawn through a conduit costs (what filling a container costs, a Reiryoku at a time). */
    static int feEach(Reiryoku.Rules r) {
        int per = r.extractor().perSecond();
        return per <= 0 ? 0 : (int) Math.ceil(Math.max(0, r.extractor().fePerTick()) * 20.0 / per);
    }

    /** Straight from the fissure, for a conduit: while it's whole, at its rate a second, on its power. */
    @Override
    public int giveReiryoku(int max, boolean simulate) {
        if (this.level == null || max <= 0 || !DateALiveConfig.conduitRules().extractorFeeds()) return 0;
        if (!checked) refreshShape();
        SpacequakeFissureBlockEntity f = fissure();
        if (f == null || missing != 0) return 0;
        Reiryoku.Rules r = rules();
        long second = this.level.getGameTime() / 20;
        if (second != conduitSecond) {
            conduitSecond = second;
            conduitGiven = 0;
        }
        int want = Math.min(max, Math.min(Math.max(0, r.extractor().perSecond() - conduitGiven), f.charge()));
        int fe = feEach(r);
        if (fe > 0) want = Math.min(want, energy.getEnergyStored() / fe);
        if (want <= 0 || simulate) return Math.max(0, want);
        int got = f.take(want);
        conduitGiven += got;
        if (got > 0) {
            energy.use(got * fe);
            DemRaidService.harvested(this.level, this.worldPosition, owner, got);
            setChanged();
        }
        return got;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) PowerIndex.add(DemUnits.EXTRACTORS, this.level, this.worldPosition);
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide()) PowerIndex.remove(DemUnits.EXTRACTORS, this.level, this.worldPosition);
        super.setRemoved();
    }

    // ================================================================================================================ saving
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putInt("energy", energy.getEnergyStored());
        tag.putInt("filling", filling);
        tag.putInt("fillingMax", fillingMax);
        tag.putInt("carry", carry);
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        energy.set(tag.getInt("energy"));
        filling = tag.contains("filling") ? tag.getInt("filling") : -1;
        fillingMax = tag.getInt("fillingMax");
        carry = tag.getInt("carry");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
}
