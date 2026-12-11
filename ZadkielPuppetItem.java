package datealive;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;

/** Yoshino's puppet: right-click and it grows into Zadkiel, the giant frost rabbit, and you're on its back ({@link ZadkielEntity}). */
public class ZadkielPuppetItem extends SpiritWeaponItem {
    public ZadkielPuppetItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getVehicle() instanceof ZadkielEntity) return InteractionResultHolder.pass(stack);
        if (level instanceof ServerLevel server) ZadkielEntity.summon(server, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
