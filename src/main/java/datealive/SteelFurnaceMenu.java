package datealive;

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

/** The Steel Blast Furnace window: iron, coal, fuel and the steel that comes out. */
public class SteelFurnaceMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 44, INPUT_Y = 17, CARBON_X = 66, CARBON_Y = 17, FUEL_X = 55, FUEL_Y = 53, OUTPUT_X = 116, OUTPUT_Y = 35;
    private static final int FURNACE_SLOTS = 4, PLAYER_END = FURNACE_SLOTS + 36;

    private final SteelFurnaceBlockEntity blockEntity;
    private final ContainerData data;

    public SteelFurnaceMenu(int containerId, Inventory playerInv, SteelFurnaceBlockEntity entity, ContainerData data) {
        super(DateALiveMod.STEEL_FURNACE_MENU.get(), containerId);
        this.blockEntity = entity;
        this.data = data;
        this.addDataSlots(data);

        this.addSlot(new SlotItemHandler(entity.inventory, SteelFurnaceBlockEntity.INPUT, INPUT_X, INPUT_Y));
        this.addSlot(new SlotItemHandler(entity.inventory, SteelFurnaceBlockEntity.CARBON, CARBON_X, CARBON_Y));
        this.addSlot(new SlotItemHandler(entity.inventory, SteelFurnaceBlockEntity.FUEL, FUEL_X, FUEL_Y));
        this.addSlot(new SlotItemHandler(entity.inventory, SteelFurnaceBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y));

        InvWrapper playerInventory = new InvWrapper(playerInv);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new SlotItemHandler(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new SlotItemHandler(playerInventory, col, 8 + col * 18, 142));
        }
    }

    /** Client side: the numbers arrive through the data slots. */
    public SteelFurnaceMenu(int containerId, Inventory playerInv, SteelFurnaceBlockEntity entity) {
        this(containerId, playerInv, entity, new SimpleContainerData(5));
    }

    public int progress() { return data.get(0); }
    public int cookTicks() { return Math.max(1, data.get(1)); }
    public int burn() { return data.get(2); }
    public int maxBurn() { return data.get(3); }
    public int wrongSpots() { return data.get(4); }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()), player, DateALiveMod.STEEL_FURNACE.get());
    }

    /** Shift-click: steel goes to your inventory; iron and coal go where they belong. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < FURNACE_SLOTS) {
            if (!this.moveItemStackTo(stack, FURNACE_SLOTS, PLAYER_END, index == SteelFurnaceBlockEntity.OUTPUT)) return ItemStack.EMPTY;
            if (index == SteelFurnaceBlockEntity.OUTPUT) slot.onQuickCraft(stack, copy);
        } else {
            boolean moved = false;
            if (SteelFurnaceBlockEntity.isValid(SteelFurnaceBlockEntity.INPUT, stack)) {
                moved = this.moveItemStackTo(stack, SteelFurnaceBlockEntity.INPUT, SteelFurnaceBlockEntity.INPUT + 1, false);
            } else if (SteelFurnaceBlockEntity.isValid(SteelFurnaceBlockEntity.CARBON, stack)) {
                moved = this.moveItemStackTo(stack, SteelFurnaceBlockEntity.CARBON, SteelFurnaceBlockEntity.FUEL + 1, false);
            } else if (SteelFurnaceBlockEntity.isValid(SteelFurnaceBlockEntity.FUEL, stack)) {
                moved = this.moveItemStackTo(stack, SteelFurnaceBlockEntity.FUEL, SteelFurnaceBlockEntity.FUEL + 1, false);
            }
            if (!moved) {
                int hotbarStart = FURNACE_SLOTS + 27;
                moved = index < hotbarStart
                        ? this.moveItemStackTo(stack, hotbarStart, PLAYER_END, false)
                        : this.moveItemStackTo(stack, FURNACE_SLOTS, hotbarStart, false);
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
