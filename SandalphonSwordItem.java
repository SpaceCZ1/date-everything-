package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Sandalphon's broadsword. Hold right-click to charge: the cyan lines on the blade glow brighter (the model switches on the
 * "datealive:charge" property), and letting go at full charge (1 second) lets loose a charged Energy Slash (twice the size,
 * through creatures and the ground, cutting a trench; normal Reiryoku cost and cooldown), and the sword swings into your next
 * attack. Letting go early does nothing. The ability keys still fire the normal Energy Slash.
 * Only someone who has Energy Slash right now can charge (see {@link SandalphonCharge#refusal}).
 */
public class SandalphonSwordItem extends SpiritWeaponItem {
    public SandalphonSwordItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    /** Why this player can't charge right now, or null (the same rule as the ability keys). */
    static String refusal(Player player) {
        return SandalphonCharge.refusal(SpiritAbilities.isSpiritUser(player),
                SpiritAbilities.getAvailableAbilities(player).contains(SandalphonCharge.ABILITY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        String refusal = refusal(player);
        if (refusal != null) {
            if (!level.isClientSide()) player.displayClientMessage(Component.literal(refusal), true);
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        if (!level.isClientSide()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.4F, 1.8F);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return SandalphonCharge.USE_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        int held = SandalphonCharge.heldTicks(getUseDuration(stack, entity), remainingUseDuration);
        if (SandalphonCharge.justFull(held) && !level.isClientSide()) {
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level.isClientSide() || !(entity instanceof Player player)) return;
        if (!SandalphonCharge.fires(SandalphonCharge.heldTicks(getUseDuration(stack, entity), timeLeft))) return;
        if (refusal(player) != null) return;                     // detransformed while charging
        boolean ready = !player.getCooldowns().isOnCooldown(this);
        AbilityExecutor.fireChargedEnergySlash(player);
        // the slash went off (it put the sword on cooldown): your sword swings into your next attack, everyone around sees
        // you swing it down from where you held it charging, and the AST notice it
        if (ready && player.getCooldowns().isOnCooldown(this) && player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(sp, new SpiritWeaponSwingSyncPayload(sp.getId(), SpiritWeaponSwingSyncPayload.CHARGED, 0));
            AstRaidService.raise(sp, AstAlert.Cause.ABILITY);
        }
    }

    /** The charge between ticks, for the first-person movement (the glow uses {@link #getCharge}, which changes per tick). */
    public static float getSmoothCharge(ItemStack stack, LivingEntity entity, float partialTick) {
        if (entity == null || !entity.isUsingItem() || entity.getUseItem() != stack) return 0.0F;
        return SandalphonCharge.chargeSmooth(SandalphonCharge.heldTicks(stack.getUseDuration(entity), entity.getUseItemRemainingTicks()) + partialTick);
    }

    /** 0 = idle, rising to 1 while right-click is held. Read by the model on the client. */
    public static float getCharge(ItemStack stack, LivingEntity entity) {
        if (entity == null || !entity.isUsingItem() || entity.getUseItem() != stack) return 0.0F;
        return SandalphonCharge.charge(SandalphonCharge.heldTicks(stack.getUseDuration(entity), entity.getUseItemRemainingTicks()));
    }
}
