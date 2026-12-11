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
 * What Isaac Westcott's fall leaves (docs/37): the Sovereign Crystal (it crafts into one of the two gifts), the Zero-Strain
 * Adeptus Core and the Omnipotent Sephira Catalyst (each bound to whoever uses it, once).
 */
public class SovereignItem extends Item {
    /** null: the crystal itself. */
    private final Westcott.Gift gift;

    public SovereignItem(Properties properties, Westcott.Gift gift) {
        super(properties);
        this.gift = gift;
    }

    public Westcott.Gift gift() {
        return gift;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (gift == null) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide() && player instanceof ServerPlayer sp && WestcottService.bind(sp, gift)) {
            if (!sp.getAbilities().instabuild) stack.shrink(1);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String line : lines(gift)) tooltip.add(Component.literal("§7" + line));
    }

    /** Its tooltip. */
    static List<String> lines(Westcott.Gift gift) {
        if (gift == null) return List.of("What's left of Beelzebub's power, from Isaac Westcott's fall.",
                "It crafts into ONE of two: the Zero-Strain Adeptus Core,", "or the Omnipotent Sephira Catalyst.");
        if (gift == Westcott.Gift.ZERO_STRAIN) return List.of("Use it to bind it to you, for good:", "Neural Strain never builds in you again",
                "(no debuffs, no blackouts; implants keep their own drawbacks).");
        return List.of("Use it to bind it to you, for good:", "overdraw builds no Spiritual Instability (it still costs health),",
                "and a second Resonance Ritual fills a third Sub-Sephira slot.");
    }
}
