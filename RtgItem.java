package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** The Military RTG as an item: its tooltip says what it makes and how much core is left (a broken one keeps its core's life). */
public class RtgItem extends BlockItem {
    public RtgItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Ticks of core left on this item (-1: a fresh one). */
    public static long life(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d != null && d.copyTag().contains(RtgBlockEntity.LIFE_KEY) ? d.copyTag().getLong(RtgBlockEntity.LIFE_KEY) : -1;
    }

    /** Its tooltip's lines. */
    public static List<String> lines(long life, Power.RtgRules r) {
        String core = r.coreLifeHours() <= 0 ? "Its core never runs down." : life < 0 ? "A fresh core: " + r.coreLifeHours() + " h of play."
                : life == 0 ? "§cIts core is spent." : "Core: " + Math.max(1, life / 72_000L) + " h left.";
        return List.of(r.output() + " FE/t, day and night, no fuel.", core, "For outposts, pylons and relays.");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String l : lines(life(stack), DateALiveConfig.rtgRules())) tooltip.add(Component.literal("§7" + l));
    }
}
