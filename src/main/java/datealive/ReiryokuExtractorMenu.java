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

/** The Fissure Extractor's window: the container going in, the full ones coming out, and its numbers (ReiryokuExtractorBlockEntity). */
public class ReiryokuExtractorMenu extends AbstractContainerMenu {
    public static final int IN_X = 26, OUT_X = 134, SLOT_Y = 48, PLAYER_Y = 114;
    public static final int OWN = 2, PLAYER_END = OWN + 36;

    private final ReiryokuExtractorBlockEntity blockEntity;
    private final BlockPos pos;
    private final ContainerData data;

    public ReiryokuExtractorMenu(int containerId, Inventory playerInv, ReiryokuExtractorBlockEntity entity, ContainerData data) {
        super(DateALiveMod.REIRYOKU_EXTRACTOR_MENU.get(), containerId);
        this.blockEntity = entity;
        this.pos = entity.getBlockPos();
        this.data = data;
        this.addDataSlots(data);
        this.addSlot(new SlotItemHandler(entity.inventory, ReiryokuExtractorBlockEntity.IN, IN_X, SLOT_Y));
        this.addSlot(new SlotItemHandler(entity.inventory, ReiryokuExtractorBlockEntity.OUT, OUT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;                                            // only the Extractor fills it
            }
        });
        InvWrapper inv = new InvWrapper(playerInv);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new SlotItemHandler(inv, col + row * 9 + 9, 8 + col * 18, PLAYER_Y + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new SlotItemHandler(inv, col, 8 + col * 18, PLAYER_Y + 58));
    }

    /** The player's side: the numbers come through the data slots. */
    public ReiryokuExtractorMenu(int containerId, Inventory playerInv, ReiryokuExtractorBlockEntity entity) {
        this(containerId, playerInv, entity, new SimpleContainerData(ReiryokuExtractorBlockEntity.DATA_COUNT));
    }

    // the game sends each number as a short: the big ones come in two halves
    private int pair(int lo, int hi) { return (data.get(lo) & 0xFFFF) | (data.get(hi) << 16); }
    private int pair(int lo) { return pair(lo, lo + 1); }

    public int energy() { return pair(0); }
    public int maxEnergy() { return Math.max(1, pair(2)); }
    public int fissureCharge() { return pair(4); }
    public int fissureCapacity() { return pair(6); }
    /** The container being filled: its Reiryoku, or -1 when none is. */
    public int filling() { return pair(8) - 1; }
    public int containerCapacity() { return Math.max(1, pair(10, 15)); }
    public int missingCasings() { return data.get(12); }
    /** Seconds until the fissure is full (0 full, -1 never). */
    public int secondsToFull() { return pair(13); }

    public Reiryoku.ExtractorStatus status() {
        Reiryoku.ExtractorStatus[] all = Reiryoku.ExtractorStatus.values();
        int i = data.get(11);
        return i >= 0 && i < all.length ? all[i] : Reiryoku.ExtractorStatus.NO_FISSURE;
    }

    public ReiryokuExtractorBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), pos), player, DateALiveMod.REIRYOKU_EXTRACTOR.get());
    }

    /** Shift-click: a container in; anything of the Extractor's out to your inventory. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < OWN) {
            if (!this.moveItemStackTo(stack, OWN, PLAYER_END, true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, ReiryokuExtractorBlockEntity.IN, ReiryokuExtractorBlockEntity.IN + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }
}
