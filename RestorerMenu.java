package datealive;

import net.minecraft.core.BlockPos;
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

/**
 * The Blueprint Restorer's window: the damaged blueprint going in, the restored one coming out, the circuit (built on the
 * player's side from the seed the server sends, with the tiles' turns), and the buttons (clickMenuButton: RestorerBlockEntity
 * START, GIVE_UP, TILE + a tile's number).
 */
public class RestorerMenu extends AbstractContainerMenu {
    public static final int GRID_X = 7, GRID_Y = 17, TILE = 18, IN_X = 8, OUT_X = 152, SLOT_Y = 129, PLAYER_Y = 170, WIDTH = 176, HEIGHT = 252;
    public static final int OWN = 2, PLAYER_END = OWN + 36;

    private final RestorerBlockEntity blockEntity;
    private final BlockPos pos;
    private final ContainerData data;
    private RestorePuzzle shown;
    private int shownSeed, shownW, shownH, shownDamage;

    public RestorerMenu(int containerId, Inventory playerInv, RestorerBlockEntity entity, ContainerData data) {
        super(DateALiveMod.RESTORER_MENU.get(), containerId);
        this.blockEntity = entity;
        this.pos = entity.getBlockPos();
        this.data = data;
        this.addDataSlots(data);
        this.addSlot(new SlotItemHandler(entity.inventory, RestorerBlockEntity.IN, IN_X, SLOT_Y));
        this.addSlot(new SlotItemHandler(entity.inventory, RestorerBlockEntity.OUT, OUT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        InvWrapper inv = new InvWrapper(playerInv);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new SlotItemHandler(inv, col + row * 9 + 9, 8 + col * 18, PLAYER_Y + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new SlotItemHandler(inv, col, 8 + col * 18, PLAYER_Y + 58));
    }

    public RestorerMenu(int containerId, Inventory playerInv, RestorerBlockEntity entity) {
        this(containerId, playerInv, entity, new SimpleContainerData(RestorerBlockEntity.DATA_COUNT));
    }

    private int pair(int lo) { return (data.get(lo) & 0xFFFF) | (data.get(lo + 1) << 16); }

    public int energy() { return pair(0); }
    public int maxEnergy() { return Math.max(1, pair(2)); }
    public boolean running() { return data.get(5) != 0; }
    public boolean auto() { return data.get(6) != 0; }
    public int ticksLeft() { return pair(7); }
    public int totalTicks() { return Math.max(1, pair(9)); }
    public int missing() { return data.get(16); }
    public int score() { return data.get(17); }

    public Salvage.RestoreStatus status() {
        Salvage.RestoreStatus[] all = Salvage.RestoreStatus.values();
        int i = data.get(4);
        return i >= 0 && i < all.length ? all[i] : Salvage.RestoreStatus.NOT_BUILT;
    }

    /** The circuit as it stands now (null while nothing's being restored, or with no puzzle). */
    public RestorePuzzle puzzle() {
        int w = data.get(11), h = data.get(12);
        if (!running() || auto() || w < 2 || h < 2) return null;
        int seed = pair(14), damage = data.get(13);
        if (shown == null || seed != shownSeed || w != shownW || h != shownH || damage != shownDamage) {
            shown = new RestorePuzzle(seed, w, h, damage);
            shownSeed = seed;
            shownW = w;
            shownH = h;
            shownDamage = damage;
        }
        int[] words = new int[RestorePuzzle.words(w, h)];
        for (int i = 0; i < words.length; i++) words[i] = data.get(18 + i) & 0xFFFF;
        shown.unpackTurns(words);
        return shown;
    }

    public RestorerBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer sp)) return true;
        if (id == RestorerBlockEntity.START) blockEntity.start(sp);
        else if (id == RestorerBlockEntity.GIVE_UP) blockEntity.giveUp();
        else if (id >= RestorerBlockEntity.TILE && id < RestorerBlockEntity.TILE + RestorePuzzle.MAX_W * RestorePuzzle.MAX_H) blockEntity.click(id - RestorerBlockEntity.TILE);
        else return false;
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), pos), player, DateALiveMod.BLUEPRINT_RESTORER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < OWN) {
            if (!this.moveItemStackTo(stack, OWN, PLAYER_END, true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, RestorerBlockEntity.IN, RestorerBlockEntity.IN + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }
}
