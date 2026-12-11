package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Prototype Workshop's controller. The Workshop is modular (WorkshopShape): a rectangle of Workshop Plating with the
 * controller standing on it and modules anywhere else on it. Power goes into the controller; Capacitor Banks hold more.
 *
 * Research (needs a Research Analyzer): a test of a guess at a part's hidden code costs power and materials and says how many
 * elements are right and in the right place, and how many are right but in the wrong place; the right code teaches the part
 * (PrototypeResearch). Building (needs a Prototype Assembler; Fusion Forge parts need a Forge): a design of known parts, its
 * parts' materials taken from the builder's inventory, then power each tick until it's done, into the output slot.
 */
public class WorkshopControllerBlockEntity extends BlockEntity {
    public static final int DATA_COUNT = 24;

    public final ItemStackHandler output = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return false; }
    };

    public final WorkshopEnergy energy;
    private WorkshopShape.Result shape = WorkshopShape.Result.none(WorkshopShape.Problem.NO_FLOOR);
    private Prototypes.Design building;
    private int ticksLeft, totalTicks;
    private UUID builder;
    private boolean scanned;

    public WorkshopControllerBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.WORKSHOP_BE.get(), pos, state);
        WorkshopShape.Rules r = rules();
        this.energy = new WorkshopEnergy(r.baseEnergy(), r.maxInput(), this::setChanged);
    }

    static WorkshopShape.Rules rules() {
        return DateALiveConfig.workshopRules();
    }

    public WorkshopShape.Result shape() {
        if (!scanned) rescan();
        return shape;
    }

    public Prototypes.Design building() { return building; }
    public int ticksLeft() { return ticksLeft; }

    /** Looks at the floor and what stands on it again. */
    public WorkshopShape.Result rescan() {
        scanned = true;
        if (this.level == null) return shape;
        Level level = this.level;
        int y = this.worldPosition.getY();
        shape = WorkshopShape.scan(this.worldPosition.getX(), this.worldPosition.getZ(), new WorkshopShape.Lookup() {
            @Override
            public boolean floor(int x, int z) {
                BlockPos p = new BlockPos(x, y - 1, z);
                return level.isLoaded(p) && level.getBlockState(p).is(DateALiveMod.WORKSHOP_PLATING.get());
            }

            @Override
            public int on(int x, int z) {
                BlockState st = level.getBlockState(new BlockPos(x, y, z));
                if (st.getBlock() instanceof WorkshopModuleBlock m) return m.module().ordinal();
                if (st.getBlock() instanceof WorkshopControllerBlock) return WorkshopShape.CONTROLLER;
                return WorkshopShape.NOTHING;
            }
        }, rules());
        energy.setCapacity(WorkshopShape.capacity(shape, rules()));
        return shape;
    }

    // ================================================================================================================ materials from her inventory
    /** "count id" lines as items and counts (lines that don't read are skipped). */
    static Map<Item, Integer> items(List<String> lines) {
        Map<Item, Integer> out = new LinkedHashMap<>();
        for (String line : lines) {
            String[] p = line.trim().split("\\s+", 2);
            if (p.length != 2) continue;
            ResourceLocation id = ResourceLocation.tryParse(p[1]);
            if (id == null) continue;
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item == null || item == Items.AIR) continue;
            try {
                out.merge(item, Math.max(0, Integer.parseInt(p[0])), Integer::sum);
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static boolean has(Player p, List<String> lines) {
        if (p.isCreative()) return true;
        for (Map.Entry<Item, Integer> e : items(lines).entrySet()) if (p.getInventory().countItem(e.getKey()) < e.getValue()) return false;
        return true;
    }

    static void take(Player p, List<String> lines) {
        if (p.isCreative()) return;
        for (Map.Entry<Item, Integer> e : items(lines).entrySet()) {
            int left = e.getValue();
            for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (!s.is(e.getKey())) continue;
                int n = Math.min(left, s.getCount());
                s.shrink(n);
                left -= n;
            }
        }
        p.getInventory().setChanged();
    }

    // ================================================================================================================ research
    public int testCost() {
        return Prototypes.testCost(PrototypeResearch.codeRules().testEnergy(), shape().count(WorkshopShape.Module.ANALYZER), rules().analyzerPercent());
    }

    public Prototypes.ResearchStatus researchStatus(Player p, Prototypes.Part part, int[] guess) {
        Prototypes.CodeRules r = PrototypeResearch.codeRules();
        Prototypes.Research research = PrototypeResearch.of(p);
        boolean known = part.basic || !PrototypeResearch.enabled(this.level) || research.solved(part);
        return Prototypes.researchStatus(shape().built(), shape().has(WorkshopShape.Module.ANALYZER), known, research.open(part), Prototypes.valid(guess, r),
                has(p, r.testMaterials()), energy.getEnergyStored(), testCost());
    }

    public void test(ServerPlayer p, Prototypes.Part part, int[] guess) {
        rescan();
        Prototypes.ResearchStatus st = researchStatus(p, part, guess);
        if (st != Prototypes.ResearchStatus.READY) {
            p.displayClientMessage(Component.literal("§c[Workshop] " + st.text() + "."), true);
            return;
        }
        take(p, PrototypeResearch.codeRules().testMaterials());
        energy.use(testCost());
        PrototypeResearch.test(p, part, guess);
        if (this.level != null) this.level.playSound(null, this.worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.6F, 1.8F);
        setChanged();
    }

    // ================================================================================================================ building
    public static List<String> materials(Prototypes.Design d) {
        return Prototypes.materials(d, DateALiveConfig.partMaterials());
    }

    public WorkshopShape.BuildStatus buildStatus(Player p, Prototypes.Design d) {
        return WorkshopShape.buildStatus(shape(), building != null, PrototypeResearch.known(p, d), d.needsForge(), output.getStackInSlot(0).isEmpty(),
                has(p, materials(d)), energy.getEnergyStored(), rules().buildFePerTick());
    }

    public void build(ServerPlayer p, Prototypes.Design d) {
        rescan();
        WorkshopShape.BuildStatus st = buildStatus(p, d);
        if (st != WorkshopShape.BuildStatus.READY) {
            p.displayClientMessage(Component.literal("§c[Workshop] " + st.text() + "."), true);
            return;
        }
        take(p, materials(d));
        building = d;
        totalTicks = ticksLeft = WorkshopShape.buildTicks(d.parts().length, shape.count(WorkshopShape.Module.ASSEMBLER), rules());
        builder = p.getUUID();
        p.displayClientMessage(Component.literal("§b[Workshop] Building your " + d.gear().title + "... §7(" + Salvage.clock(ticksLeft) + ")"), true);
        if (this.level != null) this.level.playSound(null, this.worldPosition, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
        setChanged();
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide()) return;
        if (!scanned || this.level.getGameTime() % 40 == 0) rescan();
        if (building == null) return;
        int fe = rules().buildFePerTick();
        if (!shape.built() || !shape.has(WorkshopShape.Module.ASSEMBLER) || (building.needsForge() && !shape.has(WorkshopShape.Module.FORGE))) return;
        if (energy.getEnergyStored() < fe) return;                            // paused
        energy.use(fe);
        if (--ticksLeft <= 0) finish();
        setChanged();
    }

    void finish() {
        ItemStack made = PrototypeWeaponItem.of(building);
        if (output.getStackInSlot(0).isEmpty()) output.setStackInSlot(0, made);
        else if (this.level != null) Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.1, this.worldPosition.getZ() + 0.5, made);
        ServerPlayer p = builder == null || this.level == null || this.level.getServer() == null ? null : this.level.getServer().getPlayerList().getPlayer(builder);
        if (p != null) {
            p.displayClientMessage(Component.literal("§a[Workshop] Your " + building.gear().title + " is ready."), false);
            ModAdvancements.award(p, "prototype_built");
        }
        building = null;
        ticksLeft = totalTicks = 0;
        if (this.level != null) this.level.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.5F);
    }

    /** Broken: the output spills (a build in progress is lost: its materials were spent when it started). */
    public void dropContents(Level level, BlockPos pos) {
        ItemStack s = output.getStackInSlot(0);
        if (!s.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s.copy());
            output.setStackInSlot(0, ItemStack.EMPTY);
        }
    }

    // ================================================================================================================ the window's numbers
    /**
     * 0-1 power, 2-3 its capacity, 4 the shape's problem, 5-6 the floor's size, 7-10 each module's count, 11 building, 12-13
     * ticks left, 14-15 ticks in all, 16-17 a test's power, 18-19 a build's power a tick, 20 research on, 21-23 the code's
     * length, its elements, repeats allowed.
     */
    public final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            WorkshopShape.Result s = shape;
            int e = energy.getEnergyStored(), cap = energy.getMaxEnergyStored(), cost = testCost(), fe = rules().buildFePerTick();
            Prototypes.CodeRules r = PrototypeResearch.codeRules();
            return switch (index) {
                case 0 -> e & 0xFFFF;
                case 1 -> e >>> 16;
                case 2 -> cap & 0xFFFF;
                case 3 -> cap >>> 16;
                case 4 -> s.problem().ordinal();
                case 5 -> s.width();
                case 6 -> s.depth();
                case 7, 8, 9, 10 -> s.modules()[index - 7];
                case 11 -> building != null ? 1 : 0;
                case 12 -> ticksLeft & 0xFFFF;
                case 13 -> ticksLeft >>> 16;
                case 14 -> totalTicks & 0xFFFF;
                case 15 -> totalTicks >>> 16;
                case 16 -> cost & 0xFFFF;
                case 17 -> cost >>> 16;
                case 18 -> fe & 0xFFFF;
                case 19 -> fe >>> 16;
                case 20 -> PrototypeResearch.enabled(level) ? 1 : 0;
                case 21 -> r.length();
                case 22 -> r.elements();
                case 23 -> r.repeats() ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) { }

        @Override
        public int getCount() { return DATA_COUNT; }
    };

    /** Power whose capacity follows the Capacitor Banks. */
    public static final class WorkshopEnergy extends EnergyStorage {
        private final Runnable changed;

        WorkshopEnergy(int capacity, int maxReceive, Runnable changed) {
            super(capacity, maxReceive, 0);
            this.changed = changed;
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            int got = super.receiveEnergy(toReceive, simulate);
            if (got > 0 && !simulate) changed.run();
            return got;
        }

        void setCapacity(int c) {
            this.capacity = Math.max(1, c);
            if (this.energy > this.capacity) this.energy = this.capacity;
        }

        int use(int amount) {
            int got = Math.max(0, Math.min(this.energy, amount));
            this.energy -= got;
            if (got > 0) changed.run();
            return got;
        }

        void set(int value) {
            this.energy = Math.max(0, value);
        }
    }

    // ================================================================================================================ saving
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("output", output.serializeNBT(registries));
        tag.putInt("energy", energy.getEnergyStored());
        if (building != null) {
            tag.putString("building", building.format());
            tag.putInt("ticksLeft", ticksLeft);
            tag.putInt("totalTicks", totalTicks);
        }
        if (builder != null) tag.putUUID("builder", builder);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        output.deserializeNBT(registries, tag.getCompound("output"));
        energy.set(tag.getInt("energy"));                     // trimmed to the capacity at the first scan
        building = tag.contains("building") ? Prototypes.Design.parse(tag.getString("building")) : null;
        ticksLeft = tag.getInt("ticksLeft");
        totalTicks = tag.getInt("totalTicks");
        builder = tag.hasUUID("builder") ? tag.getUUID("builder") : null;
        scanned = false;
    }
}
