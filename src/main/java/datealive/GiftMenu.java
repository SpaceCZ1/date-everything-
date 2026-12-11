package datealive;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class GiftMenu extends AbstractContainerMenu {
    private final Container giftContainer;
    public final int targetEntityId;

    // Server constructor
    public GiftMenu(int containerId, Inventory playerInventory, int targetEntityId) {
        super(DateALiveMod.GIFT_MENU.get(), containerId);
        this.targetEntityId = targetEntityId;
        this.giftContainer = new SimpleContainer(1);

        // Add the single Gift Slot in the center of the UI
        this.addSlot(new Slot(this.giftContainer, 0, 80, 35));

        // Add the standard Player Inventory slots (3x9 grid)
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }
        // Add the standard Player Hotbar slots (1x9 grid)
        for (int k = 0; k < 9; ++k) {
            this.addSlot(new Slot(playerInventory, k, 8 + k * 18, 142));
        }
    }

    public GiftMenu(int containerId, Inventory playerInv, RegistryFriendlyByteBuf data) {
        this(containerId, playerInv, data.readInt());
    }

    @Override
    public boolean stillValid(Player player) {
        // FIX: this used to always be true, so the menu stayed open when you walked away or she died
        net.minecraft.world.entity.Entity target = player.level().getEntity(this.targetEntityId);
        return target != null && target.isAlive() && player.distanceToSqr(target) <= 100.0D;
    }

    public Container getGiftContainer() {
        return giftContainer;
    }

    // Safely spits the item out if they press ESC to close the menu
    @Override
    public void removed(Player player) {
        super.removed(player);
        this.clearContainer(player, this.giftContainer);
    }

    // Prevents game crashes when Shift-Clicking items!
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();

            if (index == 0) {
                if (!this.moveItemStackTo(itemstack1, 1, 37, true)) return ItemStack.EMPTY;
            } else if (!this.moveItemStackTo(itemstack1, 0, 1, false)) {
                return ItemStack.EMPTY;
            }

            if (itemstack1.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();

            if (itemstack1.getCount() == itemstack.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, itemstack1);
        }
        return itemstack;
    }
}