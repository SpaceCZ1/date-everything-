package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Ratatoskr Manual (docs/39): use it to read it. Sneak and use it while looking at one of the mod's blocks to open the page
 * about that block. The server sends what you've found so far (ManualService.open); your game shows the book.
 */
public class ManualItem extends Item {
    public ManualItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) ManualService.open(sp, player.isShiftKeyDown());
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String line : LINES) tooltip.add(Component.literal("§7" + line));
    }

    static final List<String> LINES = List.of("Ratatoskr's field guide to spirits, Wizards, DEM and the rest.",
            "Use it to read it; sneak and use it while looking at a block", "to open the page about that block.");
}
