package datealive;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * The CR-Unit Loadout window (quick wheel: Loadout): the four module sockets of the Wiring Suit she's wearing (one per kind),
 * the Bandwidth Coil slot, and her inventory. The sockets are the suit itself: a module put in is installed, one taken out
 * comes out of the suit. A module only goes in if the loadout still fits her bandwidth; a coil goes in for good while the
 * suit has room. Any change makes the modules recalibrate for a moment (WizardSuit.changed). A Prototype module goes into its
 * kind's socket the same way, and comes back out as itself (its design is kept on the suit).
 */
public class WizardLoadoutMenu extends AbstractContainerMenu {
    public static final int SOCKET_X = 8, SOCKET_Y = 18, SOCKET_GAP = 20, COIL_X = 8, COIL_Y = 100, PLAYER_Y = 162;
    public static final int SOCKETS = 4, COIL = 4, OWN = 5, PLAYER_END = OWN + 36;

    private final Player player;
    private String last;

    public WizardLoadoutMenu(int containerId, Inventory playerInv) {
        super(DateALiveMod.WIZARD_LOADOUT_MENU.get(), containerId);
        this.player = playerInv.player;
        Sockets sockets = new Sockets();
        for (int i = 0; i < SOCKETS; i++) this.addSlot(new SlotItemHandler(sockets, i, SOCKET_X, SOCKET_Y + i * SOCKET_GAP));
        this.addSlot(new SlotItemHandler(new Coils(), 0, COIL_X, COIL_Y));

        InvWrapper inv = new InvWrapper(playerInv);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new SlotItemHandler(inv, col + row * 9 + 9, 8 + col * 18, PLAYER_Y + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new SlotItemHandler(inv, col, 8 + col * 18, PLAYER_Y + 58));
        this.last = WizardSuit.loadout(WizardSuit.suit(player)).format();
    }

    public Player player() {
        return player;
    }

    /** The item of a module (air if there's none such). */
    static Item module(Wizards.Kind k, int tier) {
        if (tier < 1 || tier > 3) return Items.AIR;
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, RealizerModuleItem.id(k, tier)));
    }

    /** A change to the suit (not the passing ones a click makes while it works things out) makes the modules recalibrate. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player.level().isClientSide()) return;
        String now = WizardSuit.loadout(WizardSuit.suit(player)).format();
        if (!now.equals(last)) {
            last = now;
            WizardSuit.changed(player);
            int ticks = WizardProgress.rules(player).bandwidth().recalibrateTicks();
            if (ticks > 0) player.displayClientMessage(Component.literal("§bRecalibrating the Realizer... §7modules back in " + (ticks + 19) / 20 + "s."), true);
        }
    }

    @Override
    public boolean stillValid(Player p) {
        return WizardProgress.isWizard(p) && !WizardSuit.suit(p).isEmpty();
    }

    /** Shift-click: a module to its socket, a coil to the coil slot; from a socket, back to your inventory. */
    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < OWN) {
            if (!this.moveItemStackTo(stack, OWN, PLAYER_END, true)) return ItemStack.EMPTY;
            slot.set(ItemStack.EMPTY);
            return copy;
        }
        boolean moved;
        if (stack.getItem() instanceof RealizerModuleItem m) {
            int target = m.coil() ? COIL : m.kind().ordinal();
            moved = this.moveItemStackTo(stack, target, target + 1, false);
        } else if (stack.getItem() instanceof PrototypeModuleItem && PrototypeModuleItem.kind(stack) != null) {
            int target = PrototypeModuleItem.kind(stack).ordinal();
            moved = this.moveItemStackTo(stack, target, target + 1, false);
        } else {
            int hotbar = OWN + 27;
            moved = index < hotbar ? this.moveItemStackTo(stack, hotbar, PLAYER_END, false) : this.moveItemStackTo(stack, OWN, hotbar, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return stack.getCount() == copy.getCount() ? ItemStack.EMPTY : copy;
    }

    // ================================================================================================================ the suit's slots
    /** The four sockets, read from and written to the Wiring Suit she wears. */
    final class Sockets implements IItemHandlerModifiable {
        @Override
        public int getSlots() {
            return SOCKETS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            ItemStack suit = WizardSuit.suit(player);
            if (suit.isEmpty() || slot < 0 || slot >= SOCKETS) return ItemStack.EMPTY;
            Wizards.Kind k = Wizards.Kind.values()[slot];
            Loadout l = WizardSuit.loadout(suit);
            if (l.prototype(k) != null && l.tier(k) > 0) return PrototypeWeaponItem.of(l.prototype(k));
            Item item = module(k, l.tier(k));
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            ItemStack suit = WizardSuit.suit(player);
            if (suit.isEmpty() || slot < 0 || slot >= SOCKETS) return;
            Wizards.Kind k = Wizards.Kind.values()[slot];
            Loadout l = WizardSuit.loadout(suit);
            if (stack.isEmpty()) l.remove(k);
            else if (stack.getItem() instanceof RealizerModuleItem m && m.kind() == k) l.install(k, m.tier());
            else if (stack.getItem() instanceof PrototypeModuleItem && PrototypeModuleItem.kind(stack) == k) l.install(PrototypeWeaponItem.design(stack));
            else return;
            WizardSuit.setLoadout(suit, l);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !getStackInSlot(slot).isEmpty() || !isItemValid(slot, stack)) return stack;
            if (!simulate) setStackInSlot(slot, stack.copyWithCount(1));
            return stack.getCount() <= 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack have = getStackInSlot(slot);
            if (have.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            if (!simulate) setStackInSlot(slot, ItemStack.EMPTY);
            return have;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < 0 || slot >= SOCKETS) return false;
            ItemStack suit = WizardSuit.suit(player);
            if (suit.isEmpty() || !WizardProgress.isWizard(player)) return false;
            Wizards.Kind k = Wizards.Kind.values()[slot];
            if (stack.getItem() instanceof PrototypeModuleItem) {
                Prototypes.Design d = PrototypeWeaponItem.design(stack);
                return d != null && d.gear().kind == k
                        && WizardSuit.loadout(suit).canInstall(d, WizardSuit.bandwidth(player), WizardProgress.rules(player).bandwidth()) == Loadout.Result.OK;
            }
            if (!(stack.getItem() instanceof RealizerModuleItem m) || m.coil() || m.kind() != k) return false;
            return WizardSuit.loadout(suit).canInstall(m.kind(), m.tier(), WizardSuit.bandwidth(player), WizardProgress.rules(player).bandwidth()) == Loadout.Result.OK;
        }
    }

    /** The coil slot: a coil put in becomes part of the suit (it never shows in the slot). */
    final class Coils implements IItemHandlerModifiable {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            if (stack.isEmpty() || !isItemValid(slot, stack)) return;
            ItemStack suit = WizardSuit.suit(player);
            Loadout l = WizardSuit.loadout(suit);
            l.addCoil();
            WizardSuit.setLoadout(suit, l);
            if (!player.level().isClientSide()) {
                player.displayClientMessage(Component.literal("§bBandwidth Coil fitted: §7this suit runs " + WizardSuit.suitBandwidth(player) + " now."), true);
            }
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !isItemValid(slot, stack)) return stack;
            if (!simulate) setStackInSlot(slot, stack.copyWithCount(1));
            return stack.getCount() <= 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;                                    // coils stay in for good
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (!(stack.getItem() instanceof RealizerModuleItem m) || !m.coil()) return false;
            ItemStack suit = WizardSuit.suit(player);
            if (suit.isEmpty() || !WizardProgress.isWizard(player)) return false;
            return WizardSuit.loadout(suit).canAddCoil(CrUnitArmorItem.model(suit), WizardProgress.rules(player).bandwidth()) == Loadout.Result.OK;
        }
    }
}
