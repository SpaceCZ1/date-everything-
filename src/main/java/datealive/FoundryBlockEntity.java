package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

/**
 * The Zero-G Foundry (docs/33): it only works in orbit (gamerule foundryAnywhere lets it work anywhere). Its window has two
 * pages: Fabricate, where it makes the custom CR-Unit's parts from what's in the maker's inventory, and Custom Suit, where a
 * Wizard designs her suit's look and has a piece built from her parts, or puts a new look on the pieces she's wearing (free).
 * One job at a time: its materials are taken when it starts, then it uses power each tick until it's done, into its one slot.
 */
public class FoundryBlockEntity extends PowerBlockEntity {
    public static final int OUT = 0;
    /** The window's numbers from 6: the job (0 none, 1 a part, 2 a piece, 3 an implant), what, how far in percent, seconds left. */
    public static final int JOB = 6, WHAT = 7, PERCENT = 8, LEFT = 9;

    int job, what, progress, total;
    String design = "";
    UUID maker;

    public FoundryBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.FOUNDRY_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, 1);
    }

    static CustomSuit.FoundryRules rules() {
        return DateALiveConfig.foundryRules();
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(OUT, FoundryMenu.OUT_X, FoundryMenu.OUT_Y, true));
    }

    @Override
    public void use(ServerPlayer player) {
        if (owner == null) setOwner(player.getUUID());
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new FoundryMenu(id, inv, this, this.dataAccess), Component.literal("Zero-G Foundry")), this.worldPosition);
    }

    /** Whether it can work here: in orbit, or anywhere with the gamerule. */
    public boolean allowed() {
        return this.level != null && (OrbitService.inOrbit(this.level) || this.level.getGameRules().getBoolean(DateALiveMod.FOUNDRY_ANYWHERE_RULE));
    }

    public boolean busy() {
        return job != 0;
    }

    // ================================================================================================================ starting a job
    public static Item item(CustomSuit.Part part) {
        Item i = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, part.id));
        return i == null ? Items.AIR : i;
    }

    public static List<String> materials(CustomSuit.Part part) {
        return DateALiveConfig.foundryMaterials(part);
    }

    /** Makes a part (Fabricate): null if it started, else why not. */
    public String make(ServerPlayer p, CustomSuit.Part part) {
        String why = CustomSuit.refusal(allowed(), false, busy(), inventory.getStackInSlot(OUT).isEmpty(), WorkshopControllerBlockEntity.has(p, materials(part)),
                true, false);
        if (why != null) return why;
        WorkshopControllerBlockEntity.take(p, materials(part));
        start(p, 1, part.ordinal(), "", rules().partSeconds());
        return null;
    }

    /** What making one of the newer implants takes (docs/34). */
    public static List<String> implantMaterials(Implants.Implant i) {
        return DateALiveConfig.monoMaterials(i);
    }

    /** Makes one of the newer implants (Implants page): null if it started, else why not. */
    public String makeImplant(ServerPlayer p, Implants.Implant i) {
        int what = Implants.Implant.foundry().indexOf(i);
        if (what < 0) return "The Foundry doesn't make that";
        String why = CustomSuit.refusal(allowed(), false, busy(), inventory.getStackInSlot(OUT).isEmpty(), WorkshopControllerBlockEntity.has(p, implantMaterials(i)),
                true, false);
        if (why != null) return why;
        WorkshopControllerBlockEntity.take(p, implantMaterials(i));
        start(p, 3, what, "", DateALiveConfig.monoRules().foundrySeconds());
        return null;
    }

    /** Builds a piece of her suit (Custom Suit): null if it started, else why not. */
    public String build(ServerPlayer p, CustomSuit.Piece piece, CustomSuit.Design d) {
        List<String> parts = CustomSuit.partLines(piece, d, rules());
        String why = CustomSuit.refusal(allowed(), false, busy(), inventory.getStackInSlot(OUT).isEmpty(), WorkshopControllerBlockEntity.has(p, parts),
                WizardProgress.isWizard(p), true);
        if (why != null) return why;
        WorkshopControllerBlockEntity.take(p, parts);
        start(p, 2, piece.ordinal(), d.format(), rules().pieceSeconds());
        return null;
    }

    /** Puts this look on every custom piece she's wearing (their parts stay as they are): how many it changed. */
    public int restyle(ServerPlayer p, CustomSuit.Look look) {
        int n = 0;
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack piece = p.getItemBySlot(s);
            if (!CustomCrUnitItem.is(piece)) continue;
            CustomSuit.Design d = CustomCrUnitItem.design(piece);
            if (d.look().equals(look)) continue;
            CustomCrUnitItem.setDesign(piece, d.with(look));
            n++;
        }
        return n;
    }

    void start(ServerPlayer p, int job, int what, String design, int seconds) {
        this.job = job;
        this.what = what;
        this.design = design;
        this.progress = 0;
        this.total = Math.max(1, seconds * 20);
        this.maker = p.getUUID();
        setChanged();
    }

    /** What the job makes. */
    ItemStack result() {
        if (job == 1) {
            CustomSuit.Part part = CustomSuit.Part.of(what);
            return part == null ? ItemStack.EMPTY : new ItemStack(item(part), part.makes);
        }
        if (job == 3) {
            List<Implants.Implant> made = Implants.Implant.foundry();
            return what < 0 || what >= made.size() ? ItemStack.EMPTY : new ItemStack(NeuralService.item(made.get(what)));
        }
        if (job == 2) {
            CustomSuit.Piece piece = CustomSuit.Piece.of(what);
            CustomSuit.Design d = CustomSuit.Design.parse(design);
            return piece == null || d == null ? ItemStack.EMPTY : CustomCrUnitItem.make(piece, d);
        }
        return ItemStack.EMPTY;
    }

    // ================================================================================================================ each tick
    CustomSuit.Status now = CustomSuit.Status.IDLE;

    @Override
    protected void tick() {
        if (!allowed()) {
            now = CustomSuit.Status.NOT_IN_ORBIT;
            active(false);
            return;
        }
        if (job == 0) {
            now = inventory.getStackInSlot(OUT).isEmpty() ? CustomSuit.Status.IDLE : CustomSuit.Status.DONE;
            active(false);
            return;
        }
        if (progress < total) {                                               // at work: power each tick
            int fe = Math.max(0, rules().fePerTick());
            if (energy.getEnergyStored() < fe) {
                now = CustomSuit.Status.NO_POWER;
                active(false);
                return;
            }
            energy.use(fe);
            progress++;
            now = CustomSuit.Status.WORKING;
            active(true);
            setChanged();
            if (progress < total) return;
        }
        ItemStack made = result();                                            // done: out it goes, when there's room
        if (!fits(OUT, made)) {
            now = CustomSuit.Status.OUTPUT_FULL;
            active(false);
            return;
        }
        output(OUT, made);
        finished(made);
        job = 0;
        progress = total = 0;
        design = "";
        now = CustomSuit.Status.DONE;
        active(false);
        setChanged();
    }

    void finished(ItemStack made) {
        ServerPlayer p = this.level == null || this.level.getServer() == null || maker == null ? null : this.level.getServer().getPlayerList().getPlayer(maker);
        if (p == null) return;
        if (job == 2) {
            ModAdvancements.award(p, "custom_piece");
            p.displayClientMessage(Component.literal("§6The Foundry has finished your " + made.getHoverName().getString() + "."), true);
        }
    }

    void active(boolean on) {
        if (this.level == null) return;
        BlockState s = getBlockState();
        if (s.hasProperty(PowerMachineBlock.ACTIVE) && s.getValue(PowerMachineBlock.ACTIVE) != on) this.level.setBlock(this.worldPosition, s.setValue(PowerMachineBlock.ACTIVE, on), 3);
    }

    @Override
    protected int status() {
        return now.ordinal();
    }

    @Override
    protected int extra(int index) {
        return switch (index) {
            case JOB -> job;
            case WHAT -> what;
            case PERCENT -> total <= 0 ? 0 : (int) Math.min(100, progress * 100L / total);
            case LEFT -> total <= 0 ? 0 : Math.max(0, (total - progress + 19) / 20);
            default -> 0;
        };
    }

    // ================================================================================================================ saved
    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("job", job);
        tag.putInt("what", what);
        tag.putInt("progress", progress);
        tag.putInt("total", total);
        tag.putString("design", design);
        if (maker != null) tag.putUUID("maker", maker);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        job = tag.getInt("job");
        what = tag.getInt("what");
        progress = tag.getInt("progress");
        total = tag.getInt("total");
        design = tag.getString("design");
        maker = tag.hasUUID("maker") ? tag.getUUID("maker") : null;
    }
}
