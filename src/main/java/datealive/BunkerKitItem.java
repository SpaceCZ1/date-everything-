package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * A Bunker Kit (Small, Medium or Large): right-click the ground to pick a design (its tier or smaller). The picker turns and
 * moves it, previews it as a ghost in the world, and builds it all at once. With a preview showing, sneak-right-click builds it
 * where it is. The kit is used up.
 */
public class BunkerKitItem extends Item {
    public final int tier;

    public BunkerKitItem(Properties properties, int tier) {
        super(properties.stacksTo(16));
        this.tier = tier;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide()) return InteractionResult.SUCCESS;
        if (!(ctx.getPlayer() instanceof ServerPlayer p)) return InteractionResult.PASS;
        if (!BunkerService.kitsOn(p.level())) {
            p.displayClientMessage(Component.literal("§cBunker kits are off on this server."), true);
            return InteractionResult.FAIL;
        }
        BlockPos pos = ctx.getClickedPos();
        int turns = Bunker.turnsFor(p.getDirection().get2DDataValue());
        PacketDistributor.sendToPlayer(p, new OpenBunkerKitPayload(pos, turns, tier, ctx.getHand().ordinal(), p.isShiftKeyDown()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Right-click the ground to pick a bunker"));
        tooltip.add(Component.literal("§7Builds " + (tier == 1 ? "Small bunkers" : tier == 2 ? "Small and Medium bunkers" : "any bunker")));
        tooltip.add(Component.literal("§8Sneak-right-click with a preview showing: build it"));
    }
}
