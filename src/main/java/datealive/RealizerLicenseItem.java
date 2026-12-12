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
 * The Realizer License: use it once to become a Wizard (WizardProgress.become). Never alongside spirit powers: a player with a
 * Sephira crystal, a Resonance partner or sealed spirits is refused, and a Wizard can't take a crystal or seal a spirit.
 * Made at a CR-Unit Fabricator with a Realizer Calibrator.
 */
public class RealizerLicenseItem extends Item {
    public RealizerLicenseItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String why = WizardProgress.licenseRefusal(player, WizardProgress.rules(player));
        if (why != null) {
            if (!level.isClientSide()) player.displayClientMessage(Component.literal("§c" + why), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            WizardProgress.become(sp);
            if (!sp.isCreative()) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Use it to become a Wizard: CR-Units,"));
        tooltip.add(Component.literal("§7Realizer modules and techniques."));
        tooltip.add(Component.literal("§cNot for anyone with spirit powers."));
    }
}
