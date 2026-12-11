package datealive;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

public class CoalGeneratorMenu extends AbstractContainerMenu {
    private final CoalGeneratorBlockEntity blockEntity;
    private final ContainerData data;

    public CoalGeneratorMenu(int containerId, Inventory playerInv, CoalGeneratorBlockEntity entity, ContainerData data) {
        super(DateALiveMod.COAL_GENERATOR_MENU.get(), containerId);
        this.blockEntity = entity;
        this.data = data;
        this.addDataSlots(data);

        // Generator Fuel Slot
        this.addSlot(new SlotItemHandler(entity.inventory, 0, 80, 35));

        // Player Inventory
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

    // Client-side fallback constructor
    public CoalGeneratorMenu(int containerId, Inventory playerInv, CoalGeneratorBlockEntity entity) {
        this(containerId, playerInv, entity, new SimpleContainerData(6)); // FIX: 6 values now (energy is split into two halves)
    }

    public int getEnergy() { return (this.data.get(0) & 0xFFFF) | (this.data.get(1) << 16); }
    public int getMaxEnergy() { return (this.data.get(2) & 0xFFFF) | (this.data.get(3) << 16); }
    public int getBurnTime() { return this.data.get(4); }
    public int getMaxBurnTime() { return this.data.get(5); }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(net.minecraft.world.inventory.ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()), player, DateALiveMod.COAL_GENERATOR_BLOCK.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}