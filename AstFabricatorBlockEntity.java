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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The CR-Unit Fabricator: a 9x9 grid, an output slot, a blueprint slot and its power. It stands on a 3x3 platform (iron
 * blocks, redstone blocks in the corners) with its add-ons around it (FabricatorShape); what it can make, and with what, is
 * FabricatorRecipes. The player picks a recipe with the arrows, fills the grid (Fill takes it from her inventory), and presses
 * Craft. A craft uses its power tick by tick and waits while there's too little; it stops if the grid, the platform, an add-on
 * or the blueprint it needs is taken away. At the end one of each item in the pattern is used up.
 */
public class AstFabricatorBlockEntity extends BlockEntity {
    public static final int GRID = 81, OUTPUT = 81, SLOTS = 82;
    public static final int DATA_COUNT = 13;

    public final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != OUTPUT;                                         // the output slot only takes what the Fabricator makes
        }
    };

    /** The Fabricator Blueprint for the recipe, if it needs one (it stays: config blueprintUses can make it wear out). */
    public final ItemStackHandler blueprint = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof FabricatorBlueprintItem;
        }
    };

    /** Its power: it only goes in (cables can't take it out); crafting uses it. */
    public final FormulaLabConsoleBlockEntity.LabEnergy energyStorage;

    private List<FabricatorShape.Spot> wrong = FabricatorShape.PLATFORM;
    private FabricatorShape.Addons addons = FabricatorShape.Addons.NONE;
    private boolean checked;
    private int selected;
    private boolean isCrafting;
    private int craftingProgress, craftTicks, craftFe;
    private String activeId = "";
    private UUID crafter;
    private FabricatorRecipes.Status status = FabricatorRecipes.Status.NOT_BUILT;

    /** For the screen: 0-1 power, 2-3 capacity, 4 progress %, 5 crafting, 6 selected recipe, 7 status, 8 add-ons, 9 wrong platform
     *  blocks, 10 the selected recipe's seconds, 11 its power a tick, 12 whether it needs a blueprint. */
    public final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            int e = energyStorage.getEnergyStored(), cap = energyStorage.getMaxEnergyStored();
            FabricatorRecipes.Recipe r = recipe();
            FabricatorRecipes.Rules rules = rules();
            return switch (index) {
                case 0 -> e & 0xFFFF;
                case 1 -> e >>> 16;
                case 2 -> cap & 0xFFFF;
                case 3 -> cap >>> 16;
                case 4 -> isCrafting && craftTicks > 0 ? Math.min(100, craftingProgress * 100 / craftTicks) : 0;
                case 5 -> isCrafting ? 1 : 0;
                case 6 -> selected;
                case 7 -> status.ordinal();
                case 8 -> addons.bits();
                case 9 -> wrong.size();
                case 10 -> r == null ? 0 : FabricatorRecipes.ticks(r, addons.arms(), rules) / 20;
                case 11 -> r == null ? 0 : FabricatorRecipes.fePerTick(r, addons.arms(), rules);
                case 12 -> r != null && rules.needsBlueprint(r.family()) ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) { }

        @Override
        public int getCount() { return DATA_COUNT; }
    };

    public AstFabricatorBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.AST_FABRICATOR_BE.get(), pos, state);
        FabricatorRecipes.Rules r = DateALiveConfig.fabricatorRules(true);
        this.energyStorage = new FormulaLabConsoleBlockEntity.LabEnergy(r.energyCapacity(), r.maxInput(), this::setChanged);
    }

    private FabricatorRecipes.Rules rulesCache;
    private long rulesAt = Long.MIN_VALUE;

    /** The config's numbers with this world's fabricatorBlueprints gamerule (read once a tick: the screen asks often). */
    FabricatorRecipes.Rules rules() {
        long now = this.level == null ? 0 : this.level.getGameTime();
        if (rulesCache != null && now == rulesAt) return rulesCache;
        boolean blueprints = this.level == null || this.level.getGameRules().getBoolean(DateALiveMod.FABRICATOR_BLUEPRINT_RULE);
        rulesCache = DateALiveConfig.fabricatorRules(blueprints);
        rulesAt = now;
        return rulesCache;
    }

    public FabricatorRecipes.Recipe recipe() {
        return FabricatorRecipes.get(selected);
    }

    public int selected() { return selected; }
    public boolean crafting() { return isCrafting; }
    public int progress() { return craftingProgress; }
    public FabricatorRecipes.Status status() { return status; }
    public FabricatorShape.Addons addons() { return addons; }

    static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? Items.AIR : BuiltInRegistries.ITEM.get(rl);
    }

    // ================================================================================================================ the multiblock
    /** Checks the platform and the add-ons now; returns the wrong platform spots (empty: it's built). */
    public List<FabricatorShape.Spot> refreshShape() {
        if (this.level == null) return wrong;
        Level lvl = this.level;
        BlockPos here = this.worldPosition;
        java.util.function.Function<FabricatorShape.Spot, FabricatorShape.Found> at = s -> found(lvl.getBlockState(here.offset(s.dx(), s.dy(), s.dz())));
        wrong = FabricatorShape.wrong(at);
        addons = wrong.isEmpty() ? FabricatorShape.addons(at, rules().maxArms()) : FabricatorShape.Addons.NONE;
        checked = true;
        return wrong;
    }

    static FabricatorShape.Found found(BlockState st) {
        if (st.is(Blocks.IRON_BLOCK)) return FabricatorShape.Found.IRON;
        if (st.is(Blocks.REDSTONE_BLOCK)) return FabricatorShape.Found.REDSTONE;
        Block b = st.getBlock();
        if (b instanceof FabricatorAddonBlock addon) {
            return switch (addon.kind()) {
                case CALIBRATOR -> FabricatorShape.Found.CALIBRATOR;
                case FORGE -> FabricatorShape.Found.FORGE;
                case REACTOR -> FabricatorShape.Found.REACTOR;
                case ARM -> FabricatorShape.Found.ARM;
            };
        }
        return st.isAir() ? FabricatorShape.Found.AIR : FabricatorShape.Found.OTHER;
    }

    public boolean formed() {
        return wrong.isEmpty();
    }

    // ================================================================================================================ the grid
    /** How full a Reiryoku Container must be for a recipe (config [reiryoku] suitReiryokuPerContainer). */
    static int reiryokuNeed() {
        return DateALiveConfig.reiryokuRules().suitNeed();
    }

    /** An item's id for the recipes (null: nothing). {@code strict}: a container that isn't full enough is FabricatorRecipes.UNFILLED. */
    static String idOf(ItemStack s, boolean strict, int need) {
        if (s.isEmpty()) return null;
        if (strict && ReiryokuContainerItem.isContainer(s) && ReiryokuContainerItem.amount(s) < need) return FabricatorRecipes.UNFILLED;
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    /** The grid as item ids (null for an empty slot); containers that aren't full enough match nothing. */
    List<String> gridIds() {
        return gridIds(true);
    }

    /** ...or, not strict, as if every container were full (to tell "the containers aren't full" from "the grid doesn't match"). */
    List<String> gridIds(boolean strict) {
        int need = reiryokuNeed();
        List<String> out = new ArrayList<>(GRID);
        for (int i = 0; i < GRID; i++) out.add(idOf(inventory.getStackInSlot(i), strict, need));
        return out;
    }

    boolean blueprintFor(FabricatorRecipes.Recipe r, FabricatorRecipes.Rules rules) {
        return !rules.needsBlueprint(r.family()) || FabricatorBlueprintItem.family(blueprint.getStackInSlot(0)) == r.family();
    }

    public FabricatorRecipes.Status computeStatus() {
        FabricatorRecipes.Recipe r = recipe();
        if (this.level == null || r == null) return status;
        FabricatorRecipes.Rules rules = rules();
        List<String> grid = gridIds();
        boolean empty = grid.stream().allMatch(java.util.Objects::isNull);
        ItemStack out = inventory.getStackInSlot(OUTPUT);
        Item result = item(r.result());
        boolean room = out.isEmpty() || (out.is(result) && out.getCount() < out.getMaxStackSize());
        boolean matches = FabricatorRecipes.matches(r, grid);
        boolean unfilled = !matches && grid.contains(FabricatorRecipes.UNFILLED) && FabricatorRecipes.matches(r, gridIds(false));
        status = FabricatorRecipes.status(isCrafting, formed(), FabricatorRecipes.missing(r, addons.present()).isEmpty(), blueprintFor(r, rules), empty,
                matches, unfilled, room, energyStorage.getEnergyStored(), FabricatorRecipes.fePerTick(r, addons.arms(), rules));
        return status;
    }

    /** The arrows: one recipe on (dir 1, -1), or a whole family (dir 2, -2). Not while crafting. */
    public void cycle(int dir) {
        if (isCrafting) return;
        selected = Math.abs(dir) >= 2 ? FabricatorRecipes.nextFamily(selected, Integer.signum(dir)) : Math.floorMod(selected + dir, FabricatorRecipes.ALL.size());
        computeStatus();
        setChanged();
    }

    /**
     * Fill: one of each item the pattern needs into each empty grid slot, from the player's inventory (only full Reiryoku Containers).
     * A container in the grid that isn't full enough is swapped for a full one, while she has any.
     */
    public void fill(ServerPlayer p) {
        FabricatorRecipes.Recipe r = recipe();
        if (isCrafting || r == null) return;
        Inventory inv = p.getInventory();
        int need = reiryokuNeed(), fullOnHand = 0;
        for (int i = 0; i < 36; i++) if (ReiryokuContainerItem.holds(inv.getItem(i), need)) fullOnHand += inv.getItem(i).getCount();
        for (int slot = 0; slot < GRID && fullOnHand > 0; slot++) {
            ItemStack s = inventory.getStackInSlot(slot);
            if (FabricatorRecipes.CONTAINER.equals(r.at(slot)) && ReiryokuContainerItem.isContainer(s) && !ReiryokuContainerItem.holds(s, need)) {
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
                fullOnHand -= Math.min(fullOnHand, s.getCount());
                if (!inv.add(s) && !s.isEmpty()) p.drop(s, false);
            }
        }
        List<String> ids = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            ids.add(idOf(s, true, need));
            counts.add(s.getCount());
        }
        int[] from = FabricatorRecipes.fill(r, gridIds(), ids, counts);
        int placed = 0;
        for (int slot = 0; slot < GRID; slot++) {
            if (from[slot] < 0) continue;
            ItemStack taken = inv.removeItem(from[slot], 1);
            if (taken.isEmpty()) continue;
            inventory.setStackInSlot(slot, taken);
            placed++;
        }
        List<String> grid = gridIds();
        Map<String, Integer> short_ = new java.util.LinkedHashMap<>();
        for (int i = 0; i < GRID; i++) if (r.at(i) != null && grid.get(i) == null) short_.merge(r.at(i), 1, Integer::sum);
        if (short_.isEmpty()) {
            p.displayClientMessage(Component.literal("§b[Fabricator] " + (placed > 0 ? "Filled " + placed + (placed == 1 ? " slot." : " slots.") : "Nothing to fill.")), true);
        } else {
            List<String> parts = new ArrayList<>();
            for (Map.Entry<String, Integer> e : short_.entrySet()) {
                parts.add(e.getValue() + (FabricatorRecipes.CONTAINER.equals(e.getKey()) ? " full " : " ") + new ItemStack(item(e.getKey())).getHoverName().getString());
            }
            p.displayClientMessage(Component.literal("§c[Fabricator] Still missing: " + String.join(", ", parts)), true);
        }
        computeStatus();
        setChanged();
    }

    /** Clear: everything in the grid back to the player (what doesn't fit drops at her feet). Not while crafting. */
    public void clear(ServerPlayer p) {
        if (isCrafting) return;
        for (int i = 0; i < GRID; i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (s.isEmpty()) continue;
            inventory.setStackInSlot(i, ItemStack.EMPTY);
            if (!p.getInventory().add(s) && !s.isEmpty()) p.drop(s, false);
        }
        computeStatus();
        setChanged();
    }

    // ================================================================================================================ crafting
    /** The Craft button. */
    public void startCrafting(ServerPlayer p) {
        if (this.level == null || isCrafting) return;
        refreshShape();
        FabricatorRecipes.Status st = computeStatus();
        FabricatorRecipes.Recipe r = recipe();
        if (!st.ready() || r == null) {
            String extra = "";
            if (st == FabricatorRecipes.Status.NOT_BUILT) extra = ": " + FabricatorShape.problem(wrong);
            if (st == FabricatorRecipes.Status.NEEDS_ADDON) {
                List<String> names = new ArrayList<>();
                for (FabricatorRecipes.Addon a : FabricatorRecipes.missing(r, addons.present())) names.add(a.title);
                extra = ": " + String.join(", ", names);
            }
            if (st == FabricatorRecipes.Status.NEEDS_BLUEPRINT) extra = " (the " + r.family().title + " blueprint, researched in a Formula Lab)";
            p.displayClientMessage(Component.literal("§c[Fabricator] " + FabricatorRecipes.text(st) + extra + "."), true);
            return;
        }
        FabricatorRecipes.Rules rules = rules();
        isCrafting = true;
        craftingProgress = 0;
        activeId = r.id();
        craftTicks = FabricatorRecipes.ticks(r, addons.arms(), rules);
        craftFe = FabricatorRecipes.fePerTick(r, addons.arms(), rules);
        crafter = p.getUUID();
        this.level.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.6F);
        computeStatus();
        setChanged();
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (!checked || this.level.getGameTime() % 20 == 0) refreshShape();
        if (isCrafting) {
            FabricatorRecipes.Recipe r = FabricatorRecipes.indexOf(activeId) < 0 ? null : FabricatorRecipes.get(FabricatorRecipes.indexOf(activeId));
            FabricatorRecipes.Rules rules = rules();
            String why = null;
            if (r == null) why = "the recipe is gone";
            else if (!formed()) why = "the platform came apart";
            else if (!FabricatorRecipes.missing(r, addons.present()).isEmpty()) why = "an add-on it needs is gone";
            else if (!blueprintFor(r, rules)) why = "its blueprint was taken out";
            else if (!FabricatorRecipes.matches(r, gridIds())) why = "the grid was changed";
            if (why != null) {
                stop(why);
            } else if (energyStorage.getEnergyStored() >= craftFe) {             // too little power: it waits
                energyStorage.use(craftFe);
                craftingProgress++;
                if (craftingProgress >= craftTicks) finish(r, rules);
                setChanged();
            }
        }
        if (this.level.getGameTime() % 10 == 0) computeStatus();
    }

    private ServerPlayer crafter() {
        return crafter == null || this.level == null || this.level.getServer() == null ? null : this.level.getServer().getPlayerList().getPlayer(crafter);
    }

    void stop(String why) {
        isCrafting = false;
        craftingProgress = 0;
        activeId = "";
        ServerPlayer p = crafter();
        if (p != null) p.displayClientMessage(Component.literal("§c[Fabricator] Crafting stopped: " + why + "."), true);
        crafter = null;
        computeStatus();
        setChanged();
    }

    private void finish(FabricatorRecipes.Recipe r, FabricatorRecipes.Rules rules) {
        isCrafting = false;
        craftingProgress = 0;
        activeId = "";
        // one of each is used up; a Reiryoku Container gives its Reiryoku and stays in the grid, emptied
        int need = reiryokuNeed();
        List<ItemStack> emptied = new ArrayList<>();
        for (int i = 0; i < GRID; i++) {
            if (r.at(i) == null) continue;
            ItemStack used = inventory.extractItem(i, 1, false);
            if (FabricatorRecipes.CONTAINER.equals(r.at(i)) && ReiryokuContainerItem.isContainer(used)) {
                ItemStack back = ReiryokuContainerItem.of(used.getItem(), ReiryokuContainerItem.amount(used) - need, ReiryokuContainerItem.max(used));
                if (inventory.getStackInSlot(i).isEmpty()) inventory.setStackInSlot(i, back);
                else emptied.add(back);
            }
        }
        ItemStack out = inventory.getStackInSlot(OUTPUT);
        Item result = item(r.result());
        ItemStack made = new ItemStack(result);
        ItemStack bpUsed = rules.needsBlueprint(r.family()) ? blueprint.getStackInSlot(0) : ItemStack.EMPTY;
        QualityItems.stamp(made, bpUsed);                                // a better blueprint makes better gear
        int count = 1;
        if (result instanceof RealizerModuleItem && this.level != null && this.level.random.nextInt(100) < QualityItems.extraChance(bpUsed)) count = 2;
        made.setCount(Math.min(made.getMaxStackSize(), count));
        if (out.isEmpty()) inventory.setStackInSlot(OUTPUT, made);
        else if (ItemStack.isSameItemSameComponents(out, made)) inventory.setStackInSlot(OUTPUT, out.copyWithCount(Math.min(out.getMaxStackSize(), out.getCount() + made.getCount())));
        else spill(made);
        String extra = made.getCount() > 1 ? " The blueprint's quality gave a second one!" : "";
        if (rules.needsBlueprint(r.family()) && rules.blueprintUses() > 0) {
            ItemStack bp = blueprint.getStackInSlot(0);
            int worn = FormulaResearch.wear(FormulaBlueprintItem.used(bp), rules.blueprintUses());
            if (worn < 0) {
                blueprint.setStackInSlot(0, ItemStack.EMPTY);
                extra += " The blueprint wore out.";
            } else {
                FormulaBlueprintItem.setUsed(bp, worn);
            }
        }
        ServerPlayer p = crafter();
        for (ItemStack s : emptied) {
            if (p != null && p.getInventory().add(s)) continue;
            if (!s.isEmpty() && this.level != null) Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.2, this.worldPosition.getZ() + 0.5, s);
        }
        if (p != null) {
            p.displayClientMessage(Component.literal("§b[Fabricator] " + r.title() + " is ready." + extra), true);
            if (r.tier() >= 3) ModAdvancements.award(p, "fabricator_tier3");
            if (r.result().startsWith("datealive:dem_")) ModAdvancements.award(p, "dem_suit");
        }
        crafter = null;
        if (this.level != null) this.level.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.4F);
        computeStatus();
    }

    /** Something made that won't fit the output slot: to the crafter, or onto the Fabricator. */
    private void spill(ItemStack s) {
        ServerPlayer p = crafter();
        if (p != null && p.getInventory().add(s)) return;
        if (!s.isEmpty() && this.level != null) Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.2, this.worldPosition.getZ() + 0.5, s);
    }

    // FIX: spill everything out when the machine is broken (called from onRemove in the block class).
    public void dropContents(Level level, BlockPos pos) {
        for (ItemStackHandler h : new ItemStackHandler[]{inventory, blueprint}) {
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack stack = h.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
                    h.setStackInSlot(i, ItemStack.EMPTY);
                }
            }
        }
    }

    // ================================================================================================================ saving
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", this.inventory.serializeNBT(registries));
        tag.put("blueprint", this.blueprint.serializeNBT(registries));
        tag.putInt("energy", this.energyStorage.getEnergyStored());
        tag.putBoolean("isCrafting", this.isCrafting);
        tag.putInt("craftingProgress", this.craftingProgress);
        tag.putInt("craftTicks", this.craftTicks);
        tag.putInt("craftFe", this.craftFe);
        tag.putString("activeRecipe", this.activeId);
        FabricatorRecipes.Recipe r = recipe();
        tag.putString("selectedRecipe", r == null ? "" : r.id());
        if (crafter != null) tag.putUUID("crafter", crafter);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        if (tag.contains("blueprint")) this.blueprint.deserializeNBT(registries, tag.getCompound("blueprint"));
        this.energyStorage.set(tag.getInt("energy"));
        this.isCrafting = tag.getBoolean("isCrafting");
        this.craftingProgress = tag.getInt("craftingProgress");
        this.craftTicks = tag.getInt("craftTicks");
        this.craftFe = tag.getInt("craftFe");
        this.activeId = tag.getString("activeRecipe");
        this.crafter = tag.hasUUID("crafter") ? tag.getUUID("crafter") : null;
        int i = FabricatorRecipes.indexOf(tag.getString("selectedRecipe"));
        this.selected = Math.max(0, i);
        // a craft from before this version (or with no recipe) stops on its first tick
        if (this.isCrafting && (this.activeId.isEmpty() || this.craftTicks <= 0)) this.activeId = "";
    }
}
