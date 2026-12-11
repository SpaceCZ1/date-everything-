package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * The Uplink Dish's window (docs/35): its two slots (a DEM Data Core in, the blueprint out), the player's inventory and the
 * dish's numbers (PowerBlockEntity's, and UplinkDishBlockEntity's from 6). Its map, Scan and Fire send UplinkActionPayload.
 */
public class UplinkMenu extends AbstractContainerMenu {
    public final UplinkDishBlockEntity be;
    private final ContainerData data;

    public UplinkMenu(int id, Inventory inv, UplinkDishBlockEntity be, ContainerData data) {
        super(DateALiveMod.UPLINK_MENU.get(), id);
        this.be = be;
        this.data = data;
        addSlot(new SlotItemHandler(be.inventory, UplinkDishBlockEntity.IN, Uplink.Layout.IN_X, Uplink.Layout.IN_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return be.mayInsert(UplinkDishBlockEntity.IN, stack);
            }
        });
        addSlot(new SlotItemHandler(be.inventory, UplinkDishBlockEntity.OUT, Uplink.Layout.OUT_X, Uplink.Layout.OUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        int px = Uplink.Layout.PLAYER_X, py = Uplink.Layout.PLAYER_Y;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col + row * 9 + 9, px + col * 18, py + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, px + col * 18, py + 58));
        addDataSlots(data);
    }

    public static UplinkMenu client(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        if (!(inv.player.level().getBlockEntity(pos) instanceof UplinkDishBlockEntity be)) throw new IllegalStateException("No Uplink Dish at " + pos);
        return new UplinkMenu(id, inv, be, new SimpleContainerData(PowerBlockEntity.DATA_COUNT));
    }

    public int get(int i) {
        return data.get(i);
    }

    public long pair(int i) {
        return (data.get(i) & 0xFFFFL) | ((data.get(i + 1) & 0xFFFFL) << 16);
    }

    public Uplink.Status status() {
        return Uplink.Status.of(data.get(5));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index <= 1) {                                                     // out of the dish
            if (!moveItemStackTo(stack, 2, this.slots.size(), true)) return ItemStack.EMPTY;
        } else {                                                              // a core goes in; nothing else does
            if (!be.mayInsert(UplinkDishBlockEntity.IN, stack) || !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(be, player);
    }
}
