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
 * The Zero-G Foundry's window (docs/33): its output slot, the player's inventory, its numbers (PowerBlockEntity's, and the
 * job's from FoundryBlockEntity.JOB). Its buttons send FoundryActionPayload.
 */
public class FoundryMenu extends AbstractContainerMenu {
    public static final int WIDTH = FoundryLayout.W, HEIGHT = FoundryLayout.H, PLAYER_X = FoundryLayout.PLAYER_X, PLAYER_Y = FoundryLayout.PLAYER_Y, OUT_X = FoundryLayout.OUT_X, OUT_Y = FoundryLayout.OUT_Y;

    public final FoundryBlockEntity be;
    private final ContainerData data;

    public FoundryMenu(int id, Inventory inv, FoundryBlockEntity be, ContainerData data) {
        super(DateALiveMod.FOUNDRY_MENU.get(), id);
        this.be = be;
        this.data = data;
        addSlot(new SlotItemHandler(be.inventory, FoundryBlockEntity.OUT, OUT_X, OUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col + row * 9 + 9, PLAYER_X + col * 18, PLAYER_Y + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, PLAYER_X + col * 18, PLAYER_Y + 58));
        addDataSlots(data);
    }

    public static FoundryMenu client(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        if (!(inv.player.level().getBlockEntity(pos) instanceof FoundryBlockEntity be)) throw new IllegalStateException("No Zero-G Foundry at " + pos);
        return new FoundryMenu(id, inv, be, new SimpleContainerData(PowerBlockEntity.DATA_COUNT));
    }

    public int get(int i) {
        return data.get(i);
    }

    public long pair(int i) {
        return (data.get(i) & 0xFFFFL) | ((data.get(i + 1) & 0xFFFFL) << 16);
    }

    public CustomSuit.Status status() {
        CustomSuit.Status[] v = CustomSuit.Status.values();
        int s = data.get(5);
        return s >= 0 && s < v.length ? v[s] : CustomSuit.Status.IDLE;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;                                       // nothing goes in: its one slot only gives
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
