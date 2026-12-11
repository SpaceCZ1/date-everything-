package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Formula Lab's console: its slots (Blank Formula, blueprint, four materials, the finished formula), its power, the lab's
 * shape (checked every second), and the research itself.
 *
 * What it researches is picked with the arrows in its window (ResearchProjects): the Spirit Formula (a Blank Formula and a
 * Formula Blueprint), or a Fabricator Blueprint for the CR-Unit Fabricator (a Blank Schematic; tier III also needs the tier II
 * blueprint it builds on, which comes back). Each has its own materials, power and difficulty.
 *
 * A research takes the Blank Formula, the blueprint and the materials out of the slots for as long as it runs (so nothing can
 * be swapped mid-way), and uses its power evenly as it goes. With the minigame (gamerule researchMinigame), the player plays
 * FormulaWave and this console plays the same inputs (WaveSession) to know the outcome; without it, the research simply runs
 * for a while and succeeds. Success: Spirit Formulas in the output slot. Failure: what the config's failureLoses says is lost,
 * the rest goes back. A research the server finds half-done when the world loads, or whose console is broken, has failed.
 */
public class FormulaLabConsoleBlockEntity extends BlockEntity {
    public static final int BLANK = 0, BLUEPRINT = 1, MATERIAL = 2, MATERIALS = 4, OUTPUT = 6, SLOTS = 7;

    public enum Mode { IDLE, GAME, AUTO }

    public final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return FormulaLabConsoleBlockEntity.isValid(slot, stack);
        }
    };

    /** What hoppers and pipes see: Blank Formulas, blueprints and materials go in, only finished formulas come out. */
    public final IItemHandler automation = new Automation();

    /** Power for the research: it only goes in (pipes can't take it out); the research uses it. */
    public final LabEnergy energy;

    /** While a research runs: [blank, blueprint, four materials]. */
    private final ItemStackHandler reserved = new ItemStackHandler(2 + MATERIALS);

    private List<FormulaLabShape.Spot> wrong = FormulaLabShape.SPOTS;      // not checked yet: assume nothing is built
    private boolean checked, wasFormed;
    private Mode mode = Mode.IDLE;
    private UUID researcher;
    private int cost, length, autoTick;
    private long used;
    private WaveSession session;
    /** The real clock (minigame inputs can't run ahead of it); tests use their own. */
    static java.util.function.LongSupplier clock = System::currentTimeMillis;
    private FormulaResearch.Status status = FormulaResearch.Status.NOT_BUILT;
    private int shownCost = FormulaResearch.Rules.DEFAULT.energyCost();
    /** The project picked in the window, and the one a research under way is for. */
    private String project = ResearchProjects.FORMULA, running = "";

    /** For the screen: 0-1 power, 2-3 capacity, 4-5 a research's cost (low and high halves), 6 status, 7 wrong spots, 8 mode, 9 progress %,
     *  10 the project picked. */
    public final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            int e = energy.getEnergyStored(), cap = energy.getMaxEnergyStored(), c = shownCost;
            return switch (index) {
                case 0 -> e & 0xFFFF;
                case 1 -> e >>> 16;
                case 2 -> cap & 0xFFFF;
                case 3 -> cap >>> 16;
                case 4 -> c & 0xFFFF;
                case 5 -> c >>> 16;
                case 6 -> status.ordinal();
                case 7 -> wrong.size();
                case 8 -> mode.ordinal();
                case 9 -> progressPercent();
                case 10 -> projectIndex();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) { }

        @Override
        public int getCount() { return DATA_COUNT; }
    };
    public static final int DATA_COUNT = 11;

    public FormulaLabConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.FORMULA_LAB_BE.get(), pos, state);
        FormulaResearch.Rules r = DateALiveConfig.researchRules();
        this.energy = new LabEnergy(Math.max(r.capacity(), DateALiveConfig.projectRules().maxEnergy()), r.maxInput(), this::setChanged);
    }

    static boolean blank(ItemStack stack) {
        return stack.is(DateALiveMod.BLANK_FORMULA.get()) || stack.is(DateALiveMod.BLANK_SCHEMATIC.get());
    }

    static boolean blueprint(ItemStack stack) {
        return stack.is(DateALiveMod.FORMULA_BLUEPRINT.get()) || stack.is(DateALiveMod.FABRICATOR_BLUEPRINT.get());
    }

    public static boolean isValid(int slot, ItemStack stack) {
        if (slot == BLANK) return blank(stack);
        if (slot == BLUEPRINT) return blueprint(stack);
        if (slot >= MATERIAL && slot < MATERIAL + MATERIALS) return !blank(stack) && !blueprint(stack);
        return false;                                                    // the output slot only takes what the lab makes
    }

    // ================================================================================================================ projects
    /** What this lab can research now (the Fabricator blueprints only while the world's fabricatorBlueprints gamerule is on). */
    public List<ResearchProjects.Project> projects() {
        boolean blueprints = this.level == null || this.level.getGameRules().getBoolean(DateALiveMod.FABRICATOR_BLUEPRINT_RULE);
        return ResearchProjects.projects(DateALiveConfig.researchRules(), DateALiveConfig.projectRules(), DateALiveConfig.fabricatorRules(blueprints));
    }

    /** The project picked (the Spirit Formula if the picked one isn't there any more). */
    public ResearchProjects.Project project() {
        List<ResearchProjects.Project> all = projects();
        for (ResearchProjects.Project p : all) if (p.id().equals(project)) return p;
        return all.get(0);
    }

    int projectIndex() {
        List<ResearchProjects.Project> all = projects();
        for (int i = 0; i < all.size(); i++) if (all.get(i).id().equals(project)) return i;
        return 0;
    }

    /** The window's arrows: the next project (dir 1) or the one before (-1). Not while a research runs. */
    public void cycleProject(int dir) {
        if (mode != Mode.IDLE) return;
        List<ResearchProjects.Project> all = projects();
        project = all.get(Math.floorMod(projectIndex() + dir, all.size())).id();
        computeStatus();
        setChanged();
    }

    /** What a project writes on, and what it makes. */
    static ItemStack blankOf(ResearchProjects.Project p) {
        return new ItemStack(p.formula() ? DateALiveMod.BLANK_FORMULA.get() : DateALiveMod.BLANK_SCHEMATIC.get());
    }

    static ItemStack resultOf(ResearchProjects.Project p, int formulas) {
        return p.formula() ? new ItemStack(DateALiveMod.SPIRIT_FORMULA.get(), Math.max(1, formulas)) : FabricatorBlueprintItem.of(p.family());
    }

    /** Whether the blueprint slot holds what this project needs there (or it needs nothing there). */
    static boolean blueprintOk(ResearchProjects.Project p, ItemStack stack) {
        if (p.formula()) return stack.is(DateALiveMod.FORMULA_BLUEPRINT.get());
        if (p.prerequisite() == null) return true;
        FabricatorRecipes.Family f = FabricatorBlueprintItem.family(stack);
        return f != null && f.id.equals(p.prerequisite());
    }

    static boolean usesBlueprintSlot(ResearchProjects.Project p) {
        return p.formula() || p.prerequisite() != null;
    }

    // ================================================================================================================ the lab
    /** Checks the lab now; returns the wrong spots (empty = complete). */
    public List<FormulaLabShape.Spot> refreshShape() {
        if (this.level == null) return wrong;
        Direction front = getBlockState().getValue(FormulaLabConsoleBlock.FACING);
        BlockPos here = this.worldPosition;
        Level lvl = this.level;
        wrong = FormulaLabShape.wrong(s -> {
            int[] o = FormulaLabShape.offset(s, front.getStepX(), front.getStepZ());
            BlockState st = lvl.getBlockState(here.offset(o[0], o[1], o[2]));
            if (st.is(DateALiveMod.FORMULA_LAB_CASING.get())) return FormulaLabShape.Found.CASING;
            if (st.is(Tags.Blocks.GLASS_BLOCKS)) return FormulaLabShape.Found.GLASS;
            return st.isAir() ? FormulaLabShape.Found.AIR : FormulaLabShape.Found.OTHER;
        });
        checked = true;
        if (formed() != wasFormed) {
            // the casings take power only while the lab is whole: tell pipes and cables to look again
            wasFormed = formed();
            for (FormulaLabShape.Spot s : FormulaLabShape.SPOTS) {
                if (s.need() != FormulaLabShape.Need.CASING) continue;
                int[] o = FormulaLabShape.offset(s, front.getStepX(), front.getStepZ());
                lvl.invalidateCapabilities(here.offset(o[0], o[1], o[2]));
            }
        }
        return wrong;
    }

    public boolean formed() {
        return wrong.isEmpty();
    }

    /** The power of the console whose lab this casing belongs to (null if none, or if that lab isn't whole). */
    public static IEnergyStorage energyFor(Level level, BlockPos casing) {
        for (int[] c : FormulaLabShape.consolesNear()) {
            BlockPos at = casing.offset(c[0], c[1], c[2]);
            if (!level.isLoaded(at)) continue;
            BlockState st = level.getBlockState(at);
            if (!st.is(DateALiveMod.FORMULA_LAB_CONSOLE.get())) continue;
            Direction f = st.getValue(FormulaLabConsoleBlock.FACING);
            int[] front = FormulaLabShape.FRONTS[c[3]];
            if (f.getStepX() != front[0] || f.getStepZ() != front[1]) continue;
            if (level.getBlockEntity(at) instanceof FormulaLabConsoleBlockEntity console && console.formed()) return console.energy;
        }
        return null;
    }

    // ================================================================================================================ materials
    /** The materials the Spirit Formula needs, as lines for the screen ("4 minecraft:diamond"). */
    public List<String> needLines() {
        List<String> out = new ArrayList<>();
        for (ResearchMaterials.Need n : needs()) out.add(n.toString());
        return out;
    }

    static List<ResearchMaterials.Need> needs() {
        return ResearchMaterials.parse(DateALiveConfig.researchRules().materials()).needs();
    }

    /** A project's materials. */
    static List<ResearchMaterials.Need> needs(ResearchProjects.Project p) {
        return ResearchMaterials.parse(p.materials()).needs();
    }

    /** An item stack as ResearchMaterials sees it. */
    record Material(ItemStack stack) implements ResearchMaterials.Stack {
        @Override
        public String id() {
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        }

        @Override
        public int count() {
            return stack.isEmpty() ? 0 : stack.getCount();
        }

        @Override
        public boolean hasTag(String tag) {
            ResourceLocation id = ResourceLocation.tryParse(tag);
            return id != null && stack.is(ItemTags.create(id));
        }
    }

    List<Material> materials() {
        List<Material> out = new ArrayList<>();
        for (int i = 0; i < MATERIALS; i++) out.add(new Material(inventory.getStackInSlot(MATERIAL + i)));
        return out;
    }

    // ================================================================================================================ status
    FormulaResearch.Status computeStatus() {
        if (this.level == null) return FormulaResearch.Status.NOT_BUILT;
        FormulaResearch.Rules r = DateALiveConfig.researchRules();
        ResearchProjects.Project p = project();
        shownCost = p.energy();
        ItemStack out = inventory.getStackInSlot(OUTPUT);
        boolean room = p.formula() ? out.isEmpty() || (out.is(DateALiveMod.SPIRIT_FORMULA.get()) && out.getCount() + r.formulas() <= out.getMaxStackSize())
                : out.isEmpty();
        status = FormulaResearch.status(this.level.getGameRules().getBoolean(DateALiveMod.FORMULA_RESEARCH_RULE), mode != Mode.IDLE, formed(),
                inventory.getStackInSlot(BLANK).is(blankOf(p).getItem()), blueprintOk(p, inventory.getStackInSlot(BLUEPRINT)),
                ResearchMaterials.plan(needs(p), materials()) != null, room, energy.getEnergyStored(), p.energy());
        return status;
    }

    public FormulaResearch.Status status() { return status; }
    public Mode mode() { return mode; }
    public UUID researcher() { return researcher; }
    public WaveSession session() { return session; }
    public long used() { return used; }

    int progressPercent() {
        if (mode == Mode.AUTO) return length <= 0 ? 0 : Math.min(100, autoTick * 100 / length);
        if (mode == Mode.GAME && session != null) return session.wave().progressPercent();
        return 0;
    }

    // ================================================================================================================ research
    /** The Start button (from the menu). */
    public void start(ServerPlayer player) {
        if (this.level == null) return;
        if (player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) > 64) return;
        refreshShape();
        FormulaResearch.Status st = computeStatus();
        ResearchProjects.Project p = project();
        if (!st.ready()) {
            String extra = st == FormulaResearch.Status.NOT_BUILT ? ": " + FormulaLabShape.problem(wrong) : "";
            player.displayClientMessage(Component.literal("§c" + FormulaResearch.text(st, p) + extra + "."), true);
            return;
        }
        FormulaResearch.Rules r = DateALiveConfig.researchRules();
        int[] take = ResearchMaterials.plan(needs(p), materials());
        if (take == null) return;

        // everything the research uses leaves the slots until it ends
        running = p.id();
        reserved.setStackInSlot(0, inventory.extractItem(BLANK, 1, false));
        reserved.setStackInSlot(1, usesBlueprintSlot(p) ? inventory.extractItem(BLUEPRINT, 1, false) : ItemStack.EMPTY);
        for (int i = 0; i < MATERIALS; i++) {
            reserved.setStackInSlot(2 + i, take[i] > 0 ? inventory.extractItem(MATERIAL + i, take[i], false) : ItemStack.EMPTY);
        }
        researcher = player.getUUID();
        cost = p.energy();
        used = 0;
        GameRules rules = this.level.getGameRules();
        if (rules.getBoolean(DateALiveMod.RESEARCH_MINIGAME_RULE)) {
            FormulaWave.Rules wave = r.wave().withDifficulty(ResearchProjects.difficulty(rules.getInt(DateALiveMod.RESEARCH_DIFFICULTY_RULE), p));
            long seed = this.level.getRandom().nextLong();
            session = new WaveSession(seed, wave, clock.getAsLong(), r.timeoutSeconds() * 1000L);
            length = wave.timeLimit();
            mode = Mode.GAME;
            PacketDistributor.sendToPlayer(player, new WaveStartPayload(this.worldPosition, seed, wave.encode()));
        } else {
            length = Math.max(1, r.autoTicks());
            autoTick = 0;
            mode = Mode.AUTO;
            player.displayClientMessage(Component.literal("§dResearch started. " + (p.formula() ? "The formula will be written" : "The blueprint will be drawn")
                    + " in about " + (length / 20) + " seconds."), true);
        }
        setActive(true);
        this.level.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.4F);
        computeStatus();
        setChanged();
    }

    /** What the player's minigame sends (WaveInputPayload). */
    public void input(ServerPlayer player, int from, int to, int[] toggles, boolean quit) {
        if (mode != Mode.GAME || session == null || !player.getUUID().equals(researcher)) return;
        if (quit) {
            finish(false, "You abandoned the research.", false);
            return;
        }
        String why = session.accept(from, to, toggles, clock.getAsLong());
        if (why != null) {
            finish(false, "The lab lost track of the research (" + why + ").", false);
            return;
        }
        useUpTo(FormulaResearch.usedBy(session.wave().tick(), length, cost));
        if (session.wave().over()) {
            switch (session.wave().outcome()) {
                case WON -> finish(true, done(), false);
                case NO_HEARTS -> finish(false, "The Reiryoku slipped away too often, and the formula collapsed.", false);
                default -> finish(false, "The research ran out of power.", false);
            }
        }
        setChanged();
    }

    private void useUpTo(long target) {
        long need = target - used;
        if (need > 0) used += energy.use((int) Math.min(Integer.MAX_VALUE, need));
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (!checked || this.level.getGameTime() % 20 == 0) refreshShape();
        switch (mode) {
            case GAME -> {
                ServerPlayer p = this.level.getServer() == null ? null : this.level.getServer().getPlayerList().getPlayer(researcher);
                if (session == null) finish(false, "The research was interrupted.", false);       // (loaded mid-game)
                else if (p == null) finish(false, "The researcher left.", false);
                else if (!formed()) finish(false, "The lab came apart during the research.", false);
                else if (session.timedOut(clock.getAsLong())) finish(false, "No word from the researcher: the research was abandoned.", false);
            }
            case AUTO -> {
                if (formed()) {                                          // a broken lab just waits
                    autoTick++;
                    useUpTo(FormulaResearch.usedBy(autoTick, length, cost));
                    if (autoTick >= length) finish(true, done(), false);
                    setChanged();
                }
            }
            default -> { }
        }
        if (this.level.getGameTime() % 10 == 0) computeStatus();
    }

    /** The project a research under way is for (the picked one if it's gone from the list). */
    ResearchProjects.Project runningProject() {
        for (ResearchProjects.Project p : projects()) if (p.id().equals(running)) return p;
        if (ResearchProjects.FORMULA.equals(running) || running.isEmpty()) return projects().get(0);
        FabricatorRecipes.Family f = FabricatorRecipes.Family.of(running);
        if (f == null) return projects().get(0);
        ResearchProjects.Rules pr = DateALiveConfig.projectRules();
        return new ResearchProjects.Project(f.id, f.title + " Blueprint", f, ResearchProjects.BLANK_SCHEMATIC, f.prerequisite, pr.materials(f),
                pr.energy()[f.tier - 1], pr.difficulty()[f.tier - 1]);
    }

    /** What the player is told when it succeeds. */
    String done() {
        ResearchProjects.Project p = runningProject();
        return p.formula() ? "The Spirit Formula is written!" : "The " + p.title() + " is drawn!";
    }

    /** The research ends: the formula or the blueprint, or what a failure costs; the player is told. */
    void finish(boolean success, String message, boolean removing) {
        if (mode == Mode.IDLE || this.level == null) return;
        FormulaResearch.Rules r = DateALiveConfig.researchRules();
        ResearchProjects.Project project = runningProject();
        Mode was = mode;
        StringBuilder text = new StringBuilder(message);
        ItemStack blank = reserved.getStackInSlot(0), blueprint = reserved.getStackInSlot(1);
        if (success) {
            giveBack(OUTPUT, resultOf(project, r.formulas()));
            if (project.formula()) {
                int worn = FormulaResearch.wear(FormulaBlueprintItem.used(blueprint), r.blueprintUses());
                if (worn < 0) {
                    text.append(" The blueprint wore out.");
                } else {
                    if (r.blueprintUses() > 0) FormulaBlueprintItem.setUsed(blueprint, worn);
                    giveBack(BLUEPRINT, blueprint);
                }
            } else {
                giveBack(BLUEPRINT, blueprint);                          // the tier II blueprint it built on comes back
            }
        } else {
            FormulaResearch.Loss loss = r.loss();
            if (!loss.materials()) for (int i = 0; i < MATERIALS; i++) giveBack(MATERIAL, reserved.getStackInSlot(2 + i));
            if (!loss.blank()) giveBack(BLANK, blank);
            if (!loss.blueprint()) giveBack(BLUEPRINT, blueprint);
            text.append(' ').append(FormulaResearch.failureText(loss));
        }
        for (int i = 0; i < reserved.getSlots(); i++) reserved.setStackInSlot(i, ItemStack.EMPTY);

        ServerPlayer p = researcher == null || this.level.getServer() == null ? null : this.level.getServer().getPlayerList().getPlayer(researcher);
        if (p != null) {
            if (was == Mode.GAME) PacketDistributor.sendToPlayer(p, new WaveResultPayload(this.worldPosition, success, text.toString()));
            else p.displayClientMessage(Component.literal((success ? "§a" : "§c") + text), false);
            if (success) ModAdvancements.award(p, project.formula() ? "formula_research" : "blueprint_research");
        }
        this.level.playSound(null, this.worldPosition, success ? SoundEvents.PLAYER_LEVELUP : SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8F, success ? 1.2F : 0.8F);
        mode = Mode.IDLE;
        session = null;
        researcher = null;
        running = "";
        if (!removing) setActive(false);
        computeStatus();
        setChanged();
    }

    /** Puts a stack back into a slot (materials into any material slot); what doesn't fit drops at the console. */
    private void giveBack(int slot, ItemStack stack) {
        if (stack == null || stack.isEmpty() || this.level == null) return;
        ItemStack rest = stack.copy();
        if (slot == MATERIAL) {
            for (int i = 0; i < MATERIALS && !rest.isEmpty(); i++) rest = insert(MATERIAL + i, rest);
        } else {
            rest = insert(slot, rest);
        }
        if (!rest.isEmpty()) {
            Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5, rest);
        }
    }

    /** Like insertItem, but the output slot takes the lab's own formulas. */
    private ItemStack insert(int slot, ItemStack stack) {
        ItemStack have = inventory.getStackInSlot(slot);
        if (have.isEmpty()) {
            int n = Math.min(stack.getCount(), stack.getMaxStackSize());
            inventory.setStackInSlot(slot, stack.copyWithCount(n));
            return n >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - n);
        }
        if (!ItemStack.isSameItemSameComponents(have, stack)) return stack;
        int n = Math.min(stack.getCount(), have.getMaxStackSize() - have.getCount());
        if (n <= 0) return stack;
        inventory.setStackInSlot(slot, have.copyWithCount(have.getCount() + n));
        return n >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - n);
    }

    private void setActive(boolean on) {
        if (this.level == null) return;
        BlockState st = getBlockState();
        if (st.hasProperty(FormulaLabConsoleBlock.ACTIVE) && st.getValue(FormulaLabConsoleBlock.ACTIVE) != on) {
            this.level.setBlock(this.worldPosition, st.setValue(FormulaLabConsoleBlock.ACTIVE, on), 3);
        }
    }

    /** The console is being broken: a research under way fails, then everything drops. */
    public void broken() {
        if (mode != Mode.IDLE) finish(false, "The console was broken during the research.", true);
        if (this.level == null) return;
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5, stack.copy());
                inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    // ================================================================================================================ saving
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.put("reserved", reserved.serializeNBT(registries));
        tag.putInt("energy", energy.getEnergyStored());
        tag.putString("mode", mode.name());
        if (researcher != null) tag.putUUID("researcher", researcher);
        tag.putInt("cost", cost);
        tag.putLong("used", used);
        tag.putInt("length", length);
        tag.putInt("autoTick", autoTick);
        tag.putString("project", project);
        tag.putString("running", running);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        reserved.deserializeNBT(registries, tag.getCompound("reserved"));
        energy.set(tag.getInt("energy"));
        try {
            mode = Mode.valueOf(tag.getString("mode"));
        } catch (IllegalArgumentException e) {
            mode = Mode.IDLE;
        }
        researcher = tag.hasUUID("researcher") ? tag.getUUID("researcher") : null;
        cost = tag.getInt("cost");
        used = tag.getLong("used");
        length = tag.getInt("length");
        autoTick = tag.getInt("autoTick");
        project = tag.contains("project") ? tag.getString("project") : ResearchProjects.FORMULA;
        running = tag.contains("running") ? tag.getString("running") : (mode == Mode.IDLE ? "" : ResearchProjects.FORMULA);
        // a minigame can't go on after the world was closed (its game is gone): with no session, the next tick fails it;
        // a research on its own goes on
    }

    /** Receive-only power, and the research's own way of using it. */
    public static final class LabEnergy extends EnergyStorage {
        private final Runnable changed;

        LabEnergy(int capacity, int maxReceive, Runnable changed) {
            super(capacity, maxReceive, 0);
            this.changed = changed;
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            int got = super.receiveEnergy(toReceive, simulate);
            if (got > 0 && !simulate) changed.run();
            return got;
        }

        /** Takes up to {@code amount} for the research; returns what it took. */
        int use(int amount) {
            int got = Math.max(0, Math.min(this.energy, amount));
            this.energy -= got;
            if (got > 0) changed.run();
            return got;
        }

        void set(int value) {
            this.energy = Math.max(0, Math.min(this.capacity, value));
        }
    }

    private final class Automation implements IItemHandler {
        @Override
        public int getSlots() { return inventory.getSlots(); }

        @Override
        public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == OUTPUT ? stack : inventory.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return isValid(slot, stack); }
    }
}
