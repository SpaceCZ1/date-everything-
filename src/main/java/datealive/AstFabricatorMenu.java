package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * The CR-Unit Fabricator window: the 9x9 grid, the output, the blueprint slot, and the numbers the screen needs (its power,
 * the recipe, the status, the add-ons) through the data slots.
 */
public class AstFabricatorMenu extends AbstractContainerMenu {
    public static final int GRID_X = 8, GRID_Y = 18, OUTPUT_X = 280, OUTPUT_Y = 104, BLUEPRINT_X = 182, BLUEPRINT_Y = 104, PLAYER_Y = 194;
    public static final int BLUEPRINT_SLOT = 82, OWN = 83, PLAYER_END = OWN + 36;

    private final AstFabricatorBlockEntity blockEntity;
    private final BlockPos pos;
    private final ContainerData data;

    public AstFabricatorMenu(int containerId, Inventory playerInv, AstFabricatorBlockEntity entity, ContainerData data) {
        super(DateALiveMod.AST_FABRICATOR_MENU.get(), containerId);
        this.blockEntity = entity;
        this.pos = entity.getBlockPos();
        this.data = data;
        this.addDataSlots(data);

        IItemHandler inventory = entity.inventory;
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new SlotItemHandler(inventory, col + row * 9, GRID_X + col * 18, GRID_Y + row * 18));
            }
        }
        this.addSlot(new SlotItemHandler(inventory, AstFabricatorBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        this.addSlot(new SlotItemHandler(entity.blueprint, 0, BLUEPRINT_X, BLUEPRINT_Y));

        IItemHandler playerInventory = new InvWrapper(playerInv);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new SlotItemHandler(playerInventory, col + row * 9 + 9, 8 + col * 18, PLAYER_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new SlotItemHandler(playerInventory, col, 8 + col * 18, PLAYER_Y + 58));
        }
    }

    // Client side: the numbers come through the data slots
    public AstFabricatorMenu(int containerId, Inventory playerInv, AstFabricatorBlockEntity entity) {
        this(containerId, playerInv, entity, new SimpleContainerData(AstFabricatorBlockEntity.DATA_COUNT));
    }

    public int getEnergy() { return (this.data.get(0) & 0xFFFF) | (this.data.get(1) << 16); }
    public int getMaxEnergy() { return Math.max(1, (this.data.get(2) & 0xFFFF) | (this.data.get(3) << 16)); }
    public int getCraftingProgress() { return this.data.get(4); }
    public boolean isCrafting() { return this.data.get(5) == 1; }
    public int getSelected() { return this.data.get(6); }

    public FabricatorRecipes.Recipe recipe() {
        return FabricatorRecipes.get(getSelected());
    }

    public FabricatorRecipes.Status status() {
        FabricatorRecipes.Status[] all = FabricatorRecipes.Status.values();
        int i = this.data.get(7);
        return i >= 0 && i < all.length ? all[i] : FabricatorRecipes.Status.NOT_BUILT;
    }

    public FabricatorShape.Addons addons() { return FabricatorShape.Addons.fromBits(this.data.get(8)); }
    public int wrongSpots() { return this.data.get(9); }
    public int seconds() { return this.data.get(10); }
    public int fePerTick() { return this.data.get(11); }
    public boolean needsBlueprint() { return this.data.get(12) == 1; }

    public AstFabricatorBlockEntity getBlockEntity() {
        return this.blockEntity;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(net.minecraft.world.inventory.ContainerLevelAccess.create(blockEntity.getLevel(), pos), player, DateALiveMod.AST_FABRICATOR_BLOCK.get());
    }

    /** Shift-click: the output and the grid to your inventory; a blueprint to its slot; anything else into the grid. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < OWN) {
            if (!this.moveItemStackTo(stack, OWN, PLAYER_END, index == AstFabricatorBlockEntity.OUTPUT)) return ItemStack.EMPTY;
            if (index == AstFabricatorBlockEntity.OUTPUT) slot.onQuickCraft(stack, copy);
        } else if (stack.getItem() instanceof FabricatorBlueprintItem) {
            if (!this.moveItemStackTo(stack, BLUEPRINT_SLOT, BLUEPRINT_SLOT + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, AstFabricatorBlockEntity.GRID, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }
}
