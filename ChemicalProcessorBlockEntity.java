package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.List;
import java.util.Map;

/**
 * The Chemical Processor. Hydrazine: Hydrogen Canisters (2), water and a catalyst (redstone) make a Hydrazine Canister, a denser,
 * hotter fuel, and give back an empty canister. Tritium: an empty canister and lithium make a Tritium Canister (isotope
 * separation), fusion fuel. The button switches the recipe. Its inputs, outputs and costs are the config's [power.processor].
 */
public class ChemicalProcessorBlockEntity extends PowerBlockEntity {
    public static final int IN = 0, CATALYST = 1, OUT = 2, EMPTIES = 3;

    public final FluidTank water;
    private final IFluidHandler intake;
    private Power.Recipe recipe = Power.Recipe.HYDRAZINE, working;
    private int done, job;
    private Power.MachineStatus status = Power.MachineStatus.NO_INPUT;

    public ChemicalProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.CHEMICAL_PROCESSOR_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, 4);
        this.water = FillOnlyTank.water(rules().waterTank(), this::setChanged);
        this.intake = new FillOnlyTank(water);
    }

    static Power.ProcessorRules rules() {
        return DateALiveConfig.processorRules();
    }

    public Power.Recipe recipe() { return recipe; }
    public Power.MachineStatus machineStatus() { return status; }

    /** The catalyst a recipe takes: {item id, count} (the config's first line), or null for none. */
    static Map.Entry<String, Integer> catalyst(Power.Recipe r, Power.ProcessorRules rules) {
        Map<String, Integer> m = Power.items(r == Power.Recipe.HYDRAZINE ? rules.hydrazineCatalyst() : rules.tritiumInput());
        return m.isEmpty() ? null : m.entrySet().iterator().next();
    }

    static boolean isItem(ItemStack s, String id) {
        return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(id);
    }

    boolean hasCatalyst(Power.Recipe r, Power.ProcessorRules rules) {
        Map.Entry<String, Integer> c = catalyst(r, rules);
        if (c == null) return true;
        ItemStack s = inventory.getStackInSlot(CATALYST);
        return isItem(s, c.getKey()) && s.getCount() >= c.getValue();
    }

    int canistersNeeded(Power.Recipe r, Power.ProcessorRules rules) {
        return r == Power.Recipe.HYDRAZINE ? Math.max(1, rules.hydrazineHydrogen()) : 1;
    }

    boolean hasCanisters(Power.Recipe r, Power.ProcessorRules rules) {
        ItemStack s = inventory.getStackInSlot(IN);
        CanisterItem.Content want = r == Power.Recipe.HYDRAZINE ? CanisterItem.Content.HYDROGEN : CanisterItem.Content.EMPTY;
        return CanisterItem.is(s, want) && s.getCount() >= canistersNeeded(r, rules);
    }

    int waterNeeded(Power.Recipe r, Power.ProcessorRules rules) {
        return r == Power.Recipe.HYDRAZINE ? Math.max(0, rules.hydrazineWater()) : 0;
    }

    static ItemStack product(Power.Recipe r) {
        return new ItemStack(r == Power.Recipe.HYDRAZINE ? DateALiveMod.HYDRAZINE_CANISTER.get() : DateALiveMod.TRITIUM_CANISTER.get());
    }

    /** The empty canisters a recipe gives back (it takes in more than it fills). */
    int empties(Power.Recipe r, Power.ProcessorRules rules) {
        return r == Power.Recipe.HYDRAZINE ? canistersNeeded(r, rules) - 1 : 0;
    }

    @Override
    protected void tick() {
        Power.ProcessorRules r = rules();
        pullWater(water, 500);
        boolean wet = water.getFluidAmount() >= waterNeeded(recipe, r), can = hasCanisters(recipe, r), cat = hasCatalyst(recipe, r);
        boolean room = fits(OUT, product(recipe)) && (empties(recipe, r) == 0 || fits(EMPTIES, CanisterItem.empty(empties(recipe, r))));
        if (working == null && wet && can && cat && room) {
            water.drain(waterNeeded(recipe, r), IFluidHandler.FluidAction.EXECUTE);
            inventory.extractItem(IN, canistersNeeded(recipe, r), false);
            Map.Entry<String, Integer> c = catalyst(recipe, r);
            if (c != null) inventory.extractItem(CATALYST, c.getValue(), false);
            working = recipe;
            job = Math.max(1, recipe == Power.Recipe.HYDRAZINE ? r.hydrazineEnergy() : r.tritiumEnergy());
            done = 0;
            setChanged();
        }
        if (working != null) {
            done += energy.use(Math.min(Math.max(1, r.fePerTick()), job - done));
            if (done >= job && fits(OUT, product(working)) && (empties(working, r) == 0 || fits(EMPTIES, CanisterItem.empty(empties(working, r))))) {
                output(OUT, product(working));
                if (empties(working, r) > 0) output(EMPTIES, CanisterItem.empty(empties(working, r)));
                ModAdvancements.award(ownerPlayer(), "fuel_canister");
                working = null;
                done = job = 0;
            }
            setChanged();
        }
        status = Power.machineStatus(working != null || wet, working != null || can, working != null || cat, working != null || room, energy.getEnergyStored(),
                r.fePerTick(), working != null);
        boolean on = status == Power.MachineStatus.WORKING;
        if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != on) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, on), 3);
    }

    @Override
    public boolean button(ServerPlayer player, int id) {
        if (id != 0) return false;
        recipe = recipe == Power.Recipe.HYDRAZINE ? Power.Recipe.TRITIUM : Power.Recipe.HYDRAZINE;
        setChanged();
        return true;
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        if (slot == IN) return CanisterItem.is(stack, CanisterItem.Content.HYDROGEN) || CanisterItem.is(stack, CanisterItem.Content.EMPTY);
        if (slot == CATALYST) {
            Power.ProcessorRules r = rules();
            for (Power.Recipe rec : Power.Recipe.values()) {
                Map.Entry<String, Integer> c = catalyst(rec, r);
                if (c != null && isItem(stack, c.getKey())) return true;
            }
        }
        return false;
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(IN, 26, 22, false), new SlotSpec(CATALYST, 46, 22, false), new SlotSpec(OUT, 134, 22, true), new SlotSpec(EMPTIES, 152, 22, true));
    }

    @Override
    public IFluidHandler fluidFor(Direction side) {
        return intake;
    }

    @Override
    public Kind kind() {
        return Kind.PROCESSOR;
    }

    @Override
    protected int status() {
        return status.ordinal();
    }

    @Override
    protected int extra(int i) {
        return switch (i) {
            case 6 -> lo(water.getFluidAmount());
            case 7 -> hi(water.getFluidAmount());
            case 8 -> lo(water.getCapacity());
            case 9 -> hi(water.getCapacity());
            case 10 -> recipe.ordinal();
            case 11 -> working == null ? 0 : Power.percent(done, job);
            case 12 -> working == null ? 0 : working.ordinal() + 1;
            default -> 0;
        };
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("water", water.writeToNBT(registries, new CompoundTag()));
        tag.putString("recipe", recipe.name());
        tag.putString("working", working == null ? "" : working.name());
        tag.putInt("done", done);
        tag.putInt("job", job);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        water.readFromNBT(registries, tag.getCompound("water"));
        recipe = "TRITIUM".equals(tag.getString("recipe")) ? Power.Recipe.TRITIUM : Power.Recipe.HYDRAZINE;
        String w = tag.getString("working");
        working = w.isEmpty() ? null : "TRITIUM".equals(w) ? Power.Recipe.TRITIUM : Power.Recipe.HYDRAZINE;
        done = tag.getInt("done");
        job = tag.getInt("job");
    }
}
