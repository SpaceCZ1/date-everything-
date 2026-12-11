package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.List;

/**
 * One window for every power block that has one (PowerBlockEntity.Kind): its slots (where the block entity says), the
 * player's inventory, its numbers (24 shorts, PowerBlockEntity.data), and its buttons (clickMenuButton ids under 128).
 */
public class PowerMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176, HEIGHT = 226, PLAYER_Y = 144;

    public final PowerBlockEntity be;
    private final ContainerData data;
    private final int own;

    public PowerMenu(int id, Inventory inv, PowerBlockEntity be, ContainerData data) {
        super(DateALiveMod.POWER_MENU.get(), id);
        this.be = be;
        this.data = data;
        List<PowerBlockEntity.SlotSpec> specs = be.slots();
        for (PowerBlockEntity.SlotSpec s : specs) addSlot(new SlotItemHandler(be.inventory, s.index(), s.x(), s.y()));
        this.own = specs.size();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, PLAYER_Y + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, PLAYER_Y + 58));
        addDataSlots(data);
    }

    /** The window in the player's game: the block entity at the position the server sent. */
    public static PowerMenu client(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        if (!(inv.player.level().getBlockEntity(pos) instanceof PowerBlockEntity be)) throw new IllegalStateException("No power block at " + pos);
        return new PowerMenu(id, inv, be, new SimpleContainerData(PowerBlockEntity.DATA_COUNT));
    }

    public int own() {
        return own;
    }

    public int get(int i) {
        return data.get(i);
    }

    /** A number sent in two halves (i: the low one). */
    public long pair(int i) {
        return (data.get(i) & 0xFFFFL) | ((data.get(i + 1) & 0xFFFFL) << 16);
    }

    public PowerBlockEntity.Kind kind() {
        return PowerBlockEntity.Kind.of(data.get(4));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return player instanceof ServerPlayer sp && be.button(sp, id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < own) {
            if (!moveItemStackTo(stack, own, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, own, false)) {
            return ItemStack.EMPTY;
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
