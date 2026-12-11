package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A DEM bio-implant. It does nothing in the hand: a Neural Surgery Station puts it in (its body slot), or takes it out again.
 * The tooltip gives its slot, its load, what it does and what it costs, with the server's numbers.
 */
public class ImplantItem extends Item {
    public final Implants.Implant implant;

    public ImplantItem(Properties properties, Implants.Implant implant) {
        super(properties);
        this.implant = implant;
    }

    public static Implants.Implant of(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ImplantItem i ? i.implant : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String line : Implants.describe(implant, DateALiveConfig.implantRules())) tooltip.add(Component.literal(line));
        tooltip.add(Component.literal("§8Installed at a Neural Surgery Station"));
    }
}
