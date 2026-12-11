package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * A Prototype Workshop module: an Assembler, a Research Analyzer, a Capacitor Bank or a Fusion Forge. It counts when it
 * stands on the Workshop's plating floor (WorkshopShape): the more of a kind, the more it does (up to the config's maxEach).
 */
public class WorkshopModuleBlock extends Block {
    private final WorkshopShape.Module module;

    public WorkshopModuleBlock(Properties properties, WorkshopShape.Module module) {
        super(properties);
        this.module = module;
    }

    public WorkshopShape.Module module() {
        return module;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Workshop module: " + module.does + "."));
        tooltip.add(Component.literal("§8Stand it on the Workshop's plating floor."));
    }
}
