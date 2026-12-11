package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Signal Scrambler: used, it floods DEM's sensors with false Reiryoku readings and lowers your Threat (once in a while, never
 * while a strike team is on its way). It's spent in the doing. The numbers are the config's [dem.scrambler].
 */
public class SignalScramblerItem extends Item {
    public SignalScramblerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        String problem = scramble(sp);
        if (problem != null) {
            sp.displayClientMessage(Component.literal(problem), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!sp.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    /** Lowers the player's Threat; returns why it can't (null: it worked). */
    static String scramble(ServerPlayer p) {
        if (!DemRaidService.eligible(p)) return "§7DEM aren't looking for you.";
        if (DemRaidService.raidOn(p)) return "§cToo late: a strike team is already on its way.";
        DemThreat.ScramblerRules r = DateALiveConfig.scramblerRules();
        DemThreat.Meter m = DemRaidService.meter(p);
        long now = p.level().getGameTime();
        if (!m.scramblerReady(now, r)) {
            long left = Math.max(0, r.cooldownMinutes() * 1200L - (now - m.lastScramble()));
            return "§eDEM are wise to it. Wait " + (left / 1200) + ":" + String.format("%02d", (left % 1200) / 20) + ".";
        }
        if (m.level() <= 0) return "§7Your Threat is already nothing.";
        int took = m.scramble(now, false, r);
        DemThreatData.get(p.getServer()).changed();
        DemRaidService.sync(p, true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.6F);
        p.displayClientMessage(Component.literal("§a[Scrambler] False readings sent. Threat -" + took + "."), true);
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DemThreat.ScramblerRules r = DateALiveConfig.scramblerRules();
        tooltip.add(Component.literal("§7Use: DEM Threat -" + r.drop() + " (once in " + r.cooldownMinutes() + " minutes)."));
        tooltip.add(Component.literal("§8Not while a strike team is on its way."));
    }
}
