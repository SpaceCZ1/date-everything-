package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Blueprint Restorer. It's a multiblock: the console, on a 3x3 floor of Restorer Frames (under it), with a Holo Emitter
 * on each side of it (left and right as you face it). It runs on power (config [restorer]).
 *
 * A damaged blueprint goes in; Restore starts the clock (longer the worse it's damaged, paused while the power is short). The
 * blueprint's circuit shows in the window, damaged tiles turned out of place: turn them to fix it (RestorePuzzle). When the
 * circuit is whole, or the time is up, or you give up, the score (the share of damaged tiles fixed) decides: at the config's
 * minScore or more, a Fabricator Blueprint of a quality rolled with that score (a better score, better odds); below it, the
 * blueprint is more damaged (at 100% it crumbles). Gamerule restoreMinigame false: no puzzle, the score is the config's autoScore.
 */
public class RestorerBlockEntity extends BlockEntity {
    public static final int IN = 0, OUT = 1, SLOTS = 2, WORDS = (RestorePuzzle.MAX_W * RestorePuzzle.MAX_H + 7) / 8, DATA_COUNT = 18 + WORDS;
    /** The window's buttons (clickMenuButton): start, give up, and a tile (TILE + its number). */
    public static final int START = 0, GIVE_UP = 1, TILE = 10;

    public final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == IN && stack.getItem() instanceof DamagedBlueprintItem;
        }
    };

    public final FormulaLabConsoleBlockEntity.LabEnergy energy;

    private boolean running, auto;
    private ItemStack working = ItemStack.EMPTY;
    private int seed, width, height, damage, ticksLeft, totalTicks;
    private int[] turns = new int[0];
    private RestorePuzzle puzzle;
    private int missing = 11;
    private UUID restorer;

    public RestorerBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.RESTORER_BE.get(), pos, state);
        Salvage.RestoreRules r = rules();
        this.energy = new FormulaLabConsoleBlockEntity.LabEnergy(r.energyCapacity(), r.maxInput(), this::setChanged);
    }

    static Salvage.RestoreRules rules() {
        return DateALiveConfig.restoreRules();
    }

    public boolean running() { return running; }
    public RestorePuzzle puzzle() { return puzzle; }
    public ItemStack working() { return working; }
    public int ticksLeft() { return ticksLeft; }

    // ================================================================================================================ the machine's shape
    /** Where its parts go: the 3x3 of frames under the console, and an emitter on each side. */
    public static List<BlockPos> frameSpots(BlockPos console) {
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) out.add(console.offset(dx, -1, dz));
        return out;
    }

    public static List<BlockPos> emitterSpots(BlockPos console, Direction facing) {
        return List.of(console.relative(facing.getClockWise()), console.relative(facing.getCounterClockWise()));
    }

    /** The spots that are wrong, now. */
    public List<BlockPos> wrongSpots() {
        List<BlockPos> out = new ArrayList<>();
        if (this.level == null) return out;
        BlockState st = this.getBlockState();
        Direction facing = st.hasProperty(RestorerBlock.FACING) ? st.getValue(RestorerBlock.FACING) : Direction.NORTH;
        for (BlockPos p : frameSpots(this.worldPosition)) if (!this.level.getBlockState(p).is(DateALiveMod.RESTORER_FRAME.get())) out.add(p);
        for (BlockPos p : emitterSpots(this.worldPosition, facing)) if (!this.level.getBlockState(p).is(DateALiveMod.HOLO_EMITTER.get())) out.add(p);
        return out;
    }

    public int refreshShape() {
        missing = wrongSpots().size();
        return missing;
    }

    public boolean built() { return missing == 0; }

    public Salvage.RestoreStatus status() {
        return Salvage.status(built(), !inventory.getStackInSlot(IN).isEmpty(), running, energy.getEnergyStored(), rules().fePerTick());
    }

    // ================================================================================================================ restoring
    /** The Restore button. */
    public void start(ServerPlayer p) {
        if (running || this.level == null) return;
        refreshShape();
        Salvage.RestoreStatus st = status();
        if (st != Salvage.RestoreStatus.READY) {
            p.displayClientMessage(Component.literal("§c[Restorer] " + st.text() + (st == Salvage.RestoreStatus.NOT_BUILT ? ": " + missing + " part"
                    + (missing == 1 ? "" : "s") + " missing or wrong." : ".")), true);
            return;
        }
        if (!inventory.getStackInSlot(OUT).isEmpty()) {
            p.displayClientMessage(Component.literal("§c[Restorer] Take out the last blueprint first."), true);
            return;
        }
        Salvage.RestoreRules r = rules();
        working = inventory.extractItem(IN, 1, false);
        damage = DamagedBlueprintItem.damage(working);
        width = r.width();
        height = r.height();
        auto = !this.level.getGameRules().getBoolean(DateALiveMod.RESTORE_MINIGAME_RULE);
        for (int attempt = 0; attempt < 10; attempt++) {                  // never one that starts whole
            seed = this.level.random.nextInt();
            puzzle = new RestorePuzzle(seed, width, height, damage);
            if (!puzzle.solved()) break;
        }
        turns = puzzle.packTurns();
        totalTicks = ticksLeft = Salvage.restoreTicks(damage, r);
        running = true;
        restorer = p.getUUID();
        p.displayClientMessage(Component.literal(auto ? "§b[Restorer] Restoring... §7(" + Salvage.clock(ticksLeft) + ")"
                : "§b[Restorer] Fix the circuit: turn the damaged tiles until power reaches every one. §7" + Salvage.clock(ticksLeft) + " on the clock."), true);
        this.level.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.6F);
        setChanged();
    }

    /** A click on a tile of the circuit. */
    public void click(int tile) {
        if (!running || auto || puzzle == null) return;
        if (!puzzle.click(tile)) return;
        turns = puzzle.packTurns();
        if (this.level != null) this.level.playSound(null, this.worldPosition, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.4F, 1.8F);
        if (puzzle.solved()) finish();
        setChanged();
    }

    public void giveUp() {
        if (running) finish();
    }

    /** The score now: the puzzle's, or the config's autoScore without it. */
    public int score() {
        if (!running || puzzle == null) return 0;
        return auto ? rules().autoScore() : puzzle.score();
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide()) return;
        if (this.level.getGameTime() % 20 == 0) refreshShape();
        if (!running) return;
        Salvage.RestoreRules r = rules();
        if (!built()) return;                                                 // a broken machine stops the clock
        if (energy.getEnergyStored() < r.fePerTick()) return;                 // paused
        energy.use(r.fePerTick());
        if (--ticksLeft <= 0) finish();
        setChanged();
    }

    void finish() {
        if (!running || this.level == null) return;
        int score = score();
        Salvage.RestoreRules r = rules();
        running = false;
        FabricatorRecipes.Family f = DamagedBlueprintItem.family(working);
        ServerPlayer p = player();
        working = ItemStack.EMPTY;
        puzzle = null;
        ticksLeft = 0;
        if (f == null) {
            setChanged();
            return;
        }
        if (Salvage.succeeded(score, r)) {
            Salvage.Quality q = Salvage.roll(this.level.random.nextLong(), score, QualityItems.rules());
            ItemStack bp = FabricatorBlueprintItem.of(f);
            QualityItems.set(bp, q);
            put(bp);
            if (p != null) {
                p.displayClientMessage(Component.literal("§a[Restorer] Restored (circuit " + score + "%): " + f.title + " blueprint, " + q.coloured() + "§a!"), false);
                ModAdvancements.award(p, "blueprint_restored");
                if (q == Salvage.Quality.LEGENDARY) ModAdvancements.award(p, "legendary_blueprint");
            }
            this.level.playSound(null, this.worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8F, 1.2F);
        } else {
            int after = Salvage.afterFailure(damage, r);
            if (after >= 100) {
                if (p != null) p.displayClientMessage(Component.literal("§c[Restorer] The restoration failed (circuit " + score + "%), and the blueprint crumbled."), false);
                this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
            } else {
                put(DamagedBlueprintItem.of(f, after));
                if (p != null) p.displayClientMessage(Component.literal("§c[Restorer] The restoration failed (circuit " + score + "%, " + r.minScore()
                        + "% needed). §7The blueprint is " + after + "% damaged now."), false);
                this.level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
        }
        setChanged();
    }

    private void put(ItemStack s) {
        if (inventory.getStackInSlot(OUT).isEmpty()) inventory.setStackInSlot(OUT, s);
        else if (this.level != null) Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.1, this.worldPosition.getZ() + 0.5, s);
    }

    ServerPlayer player() {
        if (restorer == null || this.level == null || this.level.getServer() == null) return null;
        return this.level.getServer().getPlayerList().getPlayer(restorer);
    }

    /** Broken: the slots spill, and the blueprint it was working on comes back as it was. */
    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s.copy());
                inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
        if (!working.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, working.copy());
            working = ItemStack.EMPTY;
            running = false;
        }
    }

    // ================================================================================================================ the window's numbers
    /**
     * 0-1 power, 2-3 its capacity, 4 status, 5 running, 6 no puzzle (auto), 7-8 ticks left, 9-10 ticks in all, 11 width,
     * 12 height, 13 damage, 14-15 the circuit's seed, 16 parts missing, 17 the score, 18.. the tiles' turns (8 a number).
     */
    public final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= 18) {
                int w = index - 18;
                return w < turns.length ? turns[w] & 0xFFFF : 0;
            }
            int e = energy.getEnergyStored(), cap = energy.getMaxEnergyStored();
            return switch (index) {
                case 0 -> e & 0xFFFF;
                case 1 -> e >>> 16;
                case 2 -> cap & 0xFFFF;
                case 3 -> cap >>> 16;
                case 4 -> status().ordinal();
                case 5 -> running ? 1 : 0;
                case 6 -> auto ? 1 : 0;
                case 7 -> ticksLeft & 0xFFFF;
                case 8 -> ticksLeft >>> 16;
                case 9 -> totalTicks & 0xFFFF;
                case 10 -> totalTicks >>> 16;
                case 11 -> running ? width : 0;
                case 12 -> running ? height : 0;
                case 13 -> damage;
                case 14 -> seed & 0xFFFF;
                case 15 -> seed >>> 16;
                case 16 -> missing;
                case 17 -> score();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) { }

        @Override
        public int getCount() { return DATA_COUNT; }
    };

    /** Hoppers and pipes: damaged blueprints in, restored ones out. */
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

    // ================================================================================================================ saving
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putInt("energy", energy.getEnergyStored());
        tag.putBoolean("running", running);
        if (running) {
            tag.put("working", working.saveOptional(registries));
            tag.putBoolean("auto", auto);
            tag.putInt("seed", seed);
            tag.putInt("width", width);
            tag.putInt("height", height);
            tag.putInt("damage", damage);
            tag.putInt("ticksLeft", ticksLeft);
            tag.putInt("totalTicks", totalTicks);
            tag.putIntArray("turns", turns);
        }
        if (restorer != null) tag.putUUID("restorer", restorer);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        energy.set(tag.getInt("energy"));
        running = tag.getBoolean("running");
        if (running) {
            working = ItemStack.parseOptional(registries, tag.getCompound("working"));
            auto = tag.getBoolean("auto");
            seed = tag.getInt("seed");
            width = tag.getInt("width");
            height = tag.getInt("height");
            damage = tag.getInt("damage");
            ticksLeft = tag.getInt("ticksLeft");
            totalTicks = tag.getInt("totalTicks");
            puzzle = new RestorePuzzle(seed, width, height, damage);
            puzzle.unpackTurns(tag.getIntArray("turns"));
            turns = puzzle.packTurns();
        }
        restorer = tag.hasUUID("restorer") ? tag.getUUID("restorer") : null;
    }
}
