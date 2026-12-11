package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A plain item with a few grey lines of tooltip (the Realizer Circuit, the Blank Schematic). */
public class InfoItem extends Item {
    private final String[] lines;

    public InfoItem(Properties properties, String... lines) {
        super(properties);
        this.lines = lines.clone();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String line : lines) tooltip.add(Component.literal("§7" + line));
    }
}
