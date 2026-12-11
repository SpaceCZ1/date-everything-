package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * A Formula Blueprint: how to write a Spirit Formula, found in chests. A Formula Lab needs one for each research and keeps it
 * (unless the config's blueprintUses makes blueprints wear out; the uses so far are kept on the stack).
 */
public class FormulaBlueprintItem extends Item {
    static final String USED_KEY = "datealive_blueprint_used";

    public FormulaBlueprintItem(Properties properties) {
        super(properties);
    }

    /** Researches this blueprint has been used for. */
    public static int used(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : Math.max(0, data.copyTag().getInt(USED_KEY));
    }

    public static void setUsed(ItemStack stack, int used) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(USED_KEY, used));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7How to write a Spirit Formula."));
        tooltip.add(Component.literal("§7A Formula Lab needs it to research"));
        tooltip.add(Component.literal("§7a Blank Formula."));
        int uses = DateALiveConfig.researchRules().blueprintUses();
        if (uses > 0) tooltip.add(Component.literal("§eResearches left: " + Math.max(0, uses - used(stack))));
    }
}
