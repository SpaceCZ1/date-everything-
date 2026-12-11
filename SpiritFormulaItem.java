package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Spirit Formula. On its own it does nothing any more: used on a Blank Ritual with full Reiryoku Containers around it, it starts
 * a spacequake there (BlankRitualBlock, SpacequakeRitual).
 */
public class SpiritFormulaItem extends Item {

    public SpiritFormulaItem(Properties properties) {
        super(properties);
    }

    /** What it says when it's used in the air. */
    static String hint(Reiryoku.Rules r) {
        int n = r.ritualContainers();
        return "The formula needs a Blank Ritual with " + n + (n == 1 ? " full Reiryoku Container" : " full Reiryoku Containers") + " around it.";
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) player.displayClientMessage(Component.literal("§d[Spirit Formula] " + hint(DateALiveConfig.reiryokuRules())), true);
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Reiryoku.Rules r = DateALiveConfig.reiryokuRules();
        int n = r.ritualContainers();
        tooltip.add(Component.literal("§7Use it on a Blank Ritual with " + n + " full Reiryoku"));
        tooltip.add(Component.literal("§7" + (n == 1 ? "Container" : "Containers") + " around it to start a spacequake."));
        tooltip.add(Component.literal("§8A random spirit comes; so does the AST."));
    }
}
