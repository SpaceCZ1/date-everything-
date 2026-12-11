package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * A Reiryoku Container in hand: its Reiryoku and what it holds at most are kept on the item (so the bar and the tooltip are right on
 * any server), and go with it into the block when it's placed and back out when it's broken. Empty ones stack.
 */
public class ReiryokuContainerItem extends BlockItem {
    static final String AMOUNT = "datealive_reiryoku", MAX = "datealive_reiryoku_max";

    public ReiryokuContainerItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static int amount(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : Math.max(0, d.copyTag().getInt(AMOUNT));
    }

    /** What it holds at most (the config's capacity when it was filled; 0 if it never was). */
    public static int max(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : Math.max(0, d.copyTag().getInt(MAX));
    }

    /** One container of this item with {@code amount} (an empty one carries nothing, so empties stack). */
    public static ItemStack of(Item item, int amount, int max) {
        ItemStack s = new ItemStack(item);
        set(s, amount, max);
        return s;
    }

    /** Sets what it holds (never more than {@code max}, when there is one; an empty one carries nothing). */
    public static void set(ItemStack stack, int amount, int max) {
        if (max > 0) amount = Math.min(amount, max);
        if (amount <= 0) {
            stack.remove(DataComponents.CUSTOM_DATA);
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt(AMOUNT, amount);
        tag.putInt(MAX, max > 0 ? max : amount);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static boolean isContainer(ItemStack stack) {
        return stack.getItem() instanceof ReiryokuContainerItem;
    }

    /** Whether it holds at least {@code need}. */
    public static boolean holds(ItemStack stack, int need) {
        return isContainer(stack) && amount(stack) >= need;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return amount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int max = Math.max(1, max(stack));
        return Math.round(13.0F * Math.min(amount(stack), max) / max);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return amount(stack) >= max(stack) ? 0xC070FF : 0x8A4FD8;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int a = amount(stack);
        tooltip.add(Component.literal(a > 0 ? "§d" + Reiryoku.containerText(a, max(stack)) : "§7Empty"));
        tooltip.add(Component.literal("§8Filled by a Fissure Extractor. Full ones start the spacequake ritual,"));
        tooltip.add(Component.literal("§8and go into Mk II, Mk III and DEM CR-Units at the Fabricator."));
    }
}
