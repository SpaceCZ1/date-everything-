package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A Blank Formula: an unwritten Spirit Formula, found in chests. A Formula Lab researches it into a real one. */
public class BlankFormulaItem extends Item {
    public BlankFormulaItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7An unwritten Spirit Formula."));
        tooltip.add(Component.literal("§7Research it in a Formula Lab, with a"));
        tooltip.add(Component.literal("§7Formula Blueprint, materials and power."));
    }
}
