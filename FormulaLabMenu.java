package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

import java.util.ArrayList;
import java.util.List;

/**
 * The Formula Lab window: the Blank Formula, the blueprint, four material slots and the finished formula, the lab's power,
 * what's in the way, the Research button (button 0, sent the vanilla way and checked again on the server) and the arrows that
 * pick what to research (buttons 1 and 2).
 */
public class FormulaLabMenu extends AbstractContainerMenu {
    public static final int BLANK_X = 12, BLANK_Y = 20, BLUEPRINT_X = 12, BLUEPRINT_Y = 44, MATERIAL_X = 44, MATERIAL_Y = 20,
            OUTPUT_X = 120, OUTPUT_Y = 32, PLAYER_Y = 124;
    public static final int START_BUTTON = 0, PREVIOUS_PROJECT = 1, NEXT_PROJECT = 2, MAX_PROJECTS = 16;
    private static final int LAB_SLOTS = FormulaLabConsoleBlockEntity.SLOTS, PLAYER_END = LAB_SLOTS + 36;

    private final FormulaLabConsoleBlockEntity blockEntity;
    private final ContainerData data;
    private final List<String> needs;
    private final List<ResearchProjects.Project> projects;

    public FormulaLabMenu(int containerId, Inventory playerInv, FormulaLabConsoleBlockEntity entity, ContainerData data, List<String> needs) {
        this(containerId, playerInv, entity, data, needs, entity == null ? List.of() : entity.projects());
    }

    public FormulaLabMenu(int containerId, Inventory playerInv, FormulaLabConsoleBlockEntity entity, ContainerData data, List<String> needs,
                          List<ResearchProjects.Project> projects) {
        super(DateALiveMod.FORMULA_LAB_MENU.get(), containerId);
        this.blockEntity = entity;
        this.data = data;
        this.needs = List.copyOf(needs);
        this.projects = List.copyOf(projects);
        this.addDataSlots(data);

        this.addSlot(new SlotItemHandler(entity.inventory, FormulaLabConsoleBlockEntity.BLANK, BLANK_X, BLANK_Y));
        this.addSlot(new SlotItemHandler(entity.inventory, FormulaLabConsoleBlockEntity.BLUEPRINT, BLUEPRINT_X, BLUEPRINT_Y));
        for (int i = 0; i < FormulaLabConsoleBlockEntity.MATERIALS; i++) {
            this.addSlot(new SlotItemHandler(entity.inventory, FormulaLabConsoleBlockEntity.MATERIAL + i, MATERIAL_X + (i % 2) * 18, MATERIAL_Y + (i / 2) * 18));
        }
        this.addSlot(new SlotItemHandler(entity.inventory, FormulaLabConsoleBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y));

        InvWrapper playerInventory = new InvWrapper(playerInv);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new SlotItemHandler(playerInventory, col + row * 9 + 9, 8 + col * 18, PLAYER_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new SlotItemHandler(playerInventory, col, 8 + col * 18, PLAYER_Y + 58));
        }
    }

    /** Client side: the console's position, the Spirit Formula's materials and the projects come with the window; the numbers
     *  through the data slots. */
    public FormulaLabMenu(int containerId, Inventory playerInv, FriendlyByteBuf buf) {
        this(containerId, playerInv, (FormulaLabConsoleBlockEntity) playerInv.player.level().getBlockEntity(buf.readBlockPos()),
                new SimpleContainerData(FormulaLabConsoleBlockEntity.DATA_COUNT), readNeeds(buf), readProjects(buf));
    }

    /** The projects, for the window: id, title, what goes in the blueprint slot, materials, power. */
    static void writeProjects(FriendlyByteBuf buf, List<ResearchProjects.Project> projects) {
        int n = Math.min(MAX_PROJECTS, projects.size());
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            ResearchProjects.Project p = projects.get(i);
            buf.writeUtf(Fraxinus.clip(p.id(), 32), 32);
            buf.writeUtf(Fraxinus.clip(p.title(), 48), 48);
            buf.writeUtf(p.prerequisite() == null ? "" : Fraxinus.clip(p.prerequisite(), 32), 32);
            writeNeeds(buf, p.materials());
            buf.writeVarInt(Math.max(0, p.energy()));
        }
    }

    static List<ResearchProjects.Project> readProjects(FriendlyByteBuf buf) {
        if (!buf.isReadable()) return List.of();
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_PROJECTS) throw new IllegalStateException("bad projects list " + n);
        List<ResearchProjects.Project> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String id = buf.readUtf(32), title = buf.readUtf(48), pre = buf.readUtf(32);
            List<String> mats = readNeeds(buf);
            int energy = buf.readVarInt();
            FabricatorRecipes.Family f = FabricatorRecipes.Family.of(id);
            out.add(new ResearchProjects.Project(id, title, f, f == null ? ResearchProjects.BLANK_FORMULA : ResearchProjects.BLANK_SCHEMATIC,
                    pre.isEmpty() ? null : pre, mats, energy, 100));
        }
        return out;
    }

    static void writeNeeds(FriendlyByteBuf buf, List<String> needs) {
        int n = Math.min(ResearchMaterials.MAX_KINDS, needs.size());
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) buf.writeUtf(Fraxinus.clip(needs.get(i), 80), 80);
    }

    static List<String> readNeeds(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > ResearchMaterials.MAX_KINDS) throw new IllegalStateException("bad materials list " + n);
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(buf.readUtf(80));
        return out;
    }

    /** The picked project's materials. */
    public List<String> needs() {
        ResearchProjects.Project p = project();
        return p == null ? needs : p.materials();
    }

    public List<ResearchProjects.Project> projects() { return projects; }

    /** The project picked (null if the window knows none). */
    public ResearchProjects.Project project() {
        return projects.isEmpty() ? null : projects.get(Math.floorMod(data.get(10), projects.size()));
    }
    public int energy() { return (data.get(0) & 0xFFFF) | (data.get(1) << 16); }
    public int capacity() { return Math.max(1, (data.get(2) & 0xFFFF) | (data.get(3) << 16)); }
    public int cost() { return (data.get(4) & 0xFFFF) | (data.get(5) << 16); }

    public FormulaResearch.Status status() {
        FormulaResearch.Status[] all = FormulaResearch.Status.values();
        int i = data.get(6);
        return i >= 0 && i < all.length ? all[i] : FormulaResearch.Status.NOT_BUILT;
    }

    public int wrongSpots() { return data.get(7); }

    public FormulaLabConsoleBlockEntity.Mode mode() {
        FormulaLabConsoleBlockEntity.Mode[] all = FormulaLabConsoleBlockEntity.Mode.values();
        int i = data.get(8);
        return i >= 0 && i < all.length ? all[i] : FormulaLabConsoleBlockEntity.Mode.IDLE;
    }

    public int progress() { return data.get(9); }

    /** The material slots as ResearchMaterials sees them (for the screen's list of what's missing). */
    public List<ResearchMaterials.Stack> materialStacks() {
        List<ResearchMaterials.Stack> out = new ArrayList<>();
        for (int i = 0; i < FormulaLabConsoleBlockEntity.MATERIALS; i++) {
            out.add(new FormulaLabConsoleBlockEntity.Material(this.slots.get(FormulaLabConsoleBlockEntity.MATERIAL + i).getItem()));
        }
        return out;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == START_BUTTON && player instanceof ServerPlayer sp) {
            blockEntity.start(sp);
            return true;
        }
        if ((id == PREVIOUS_PROJECT || id == NEXT_PROJECT) && player instanceof ServerPlayer) {
            blockEntity.cycleProject(id == NEXT_PROJECT ? 1 : -1);
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()), player, DateALiveMod.FORMULA_LAB_CONSOLE.get());
    }

    /** Shift-click: the formula goes to your inventory; Blank Formulas, blueprints and materials go where they belong. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < LAB_SLOTS) {
            if (!this.moveItemStackTo(stack, LAB_SLOTS, PLAYER_END, index == FormulaLabConsoleBlockEntity.OUTPUT)) return ItemStack.EMPTY;
            if (index == FormulaLabConsoleBlockEntity.OUTPUT) slot.onQuickCraft(stack, copy);
        } else {
            boolean moved;
            if (FormulaLabConsoleBlockEntity.isValid(FormulaLabConsoleBlockEntity.BLANK, stack)) {
                moved = this.moveItemStackTo(stack, FormulaLabConsoleBlockEntity.BLANK, FormulaLabConsoleBlockEntity.BLANK + 1, false);
            } else if (FormulaLabConsoleBlockEntity.isValid(FormulaLabConsoleBlockEntity.BLUEPRINT, stack)) {
                moved = this.moveItemStackTo(stack, FormulaLabConsoleBlockEntity.BLUEPRINT, FormulaLabConsoleBlockEntity.BLUEPRINT + 1, false);
            } else {
                moved = this.moveItemStackTo(stack, FormulaLabConsoleBlockEntity.MATERIAL, FormulaLabConsoleBlockEntity.MATERIAL + FormulaLabConsoleBlockEntity.MATERIALS, false);
            }
            if (!moved) {
                int hotbarStart = LAB_SLOTS + 27;
                moved = index < hotbarStart
                        ? this.moveItemStackTo(stack, hotbarStart, PLAYER_END, false)
                        : this.moveItemStackTo(stack, LAB_SLOTS, hotbarStart, false);
            }
            if (!moved) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }
}
