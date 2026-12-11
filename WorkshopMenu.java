package datealive;

import net.minecraft.core.BlockPos;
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

/**
 * The Prototype Workshop's window: its output slot, the player's inventory, and the Workshop's numbers. What the player picks
 * (the part to research and her guess, the design) stays in her window (WorkshopScreen) until she presses Test or Build
 * (WorkshopActionPayload).
 */
public class WorkshopMenu extends AbstractContainerMenu {
    public static final int WIDTH = 232, HEIGHT = 226, OUT_X = 206, OUT_Y = 124, PLAYER_X = 36, PLAYER_Y = 144;
    public static final int OWN = 1, PLAYER_END = OWN + 36;

    private final WorkshopControllerBlockEntity blockEntity;
    private final BlockPos pos;
    private final ContainerData data;

    public WorkshopMenu(int containerId, Inventory playerInv, WorkshopControllerBlockEntity entity, ContainerData data) {
        super(DateALiveMod.WORKSHOP_MENU.get(), containerId);
        this.blockEntity = entity;
        this.pos = entity.getBlockPos();
        this.data = data;
        this.addDataSlots(data);
        this.addSlot(new SlotItemHandler(entity.output, 0, OUT_X, OUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        InvWrapper inv = new InvWrapper(playerInv);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new SlotItemHandler(inv, col + row * 9 + 9, PLAYER_X + col * 18, PLAYER_Y + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new SlotItemHandler(inv, col, PLAYER_X + col * 18, PLAYER_Y + 58));
    }

    public WorkshopMenu(int containerId, Inventory playerInv, WorkshopControllerBlockEntity entity) {
        this(containerId, playerInv, entity, new SimpleContainerData(WorkshopControllerBlockEntity.DATA_COUNT));
    }

    private int pair(int lo) { return (data.get(lo) & 0xFFFF) | (data.get(lo + 1) << 16); }

    public int energy() { return pair(0); }
    public int maxEnergy() { return Math.max(1, pair(2)); }

    public WorkshopShape.Problem problem() {
        WorkshopShape.Problem[] all = WorkshopShape.Problem.values();
        int i = data.get(4);
        return i >= 0 && i < all.length ? all[i] : WorkshopShape.Problem.NO_FLOOR;
    }

    public boolean built() { return problem() == WorkshopShape.Problem.NONE; }
    public int floorWidth() { return data.get(5); }
    public int floorDepth() { return data.get(6); }
    public int count(WorkshopShape.Module m) { return data.get(7 + m.ordinal()); }
    public boolean building() { return data.get(11) != 0; }
    public int ticksLeft() { return pair(12); }
    public int totalTicks() { return Math.max(1, pair(14)); }
    public int testCost() { return pair(16); }
    public int buildFePerTick() { return pair(18); }
    public boolean researchOn() { return data.get(20) != 0; }

    /** The world's code rules, as the server has them (the player's game may have other config numbers). */
    public Prototypes.CodeRules codeRules() {
        Prototypes.CodeRules c = PrototypeResearch.codeRules();
        int len = data.get(21), el = data.get(22);
        return new Prototypes.CodeRules(len > 0 ? len : c.length(), el > 0 ? el : c.elements(), len > 0 ? data.get(23) != 0 : c.repeats(), c.testEnergy(),
                c.testMaterials(), c.clues(), c.history());
    }

    public WorkshopControllerBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public BlockPos pos() {
        return pos;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), pos), player, DateALiveMod.WORKSHOP_CONTROLLER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem() || index >= OWN) return ItemStack.EMPTY;   // only the output moves
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (!this.moveItemStackTo(stack, OWN, PLAYER_END, true)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
