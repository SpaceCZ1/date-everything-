package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;

/**
 * The Purification Seal: use it to give up your Sephira crystal and become human again (the rules are in CrystalRelease).
 * Survival: the crystal is lost and the seal is used up. Creative: the crystal comes back and the seal stays.
 */
public class PurificationSealItem extends Item {
    public PurificationSealItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String primary = player.getData(DateALiveMod.SPIRIT_TYPE);
        CrystalRelease.Result result = CrystalRelease.decide(primary, player.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE),
                !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty(), player.getData(DateALiveMod.IS_TRANSFORMED), player.isCreative());
        if (!result.ok()) {
            if (!level.isClientSide()) player.displayClientMessage(Component.literal("§c" + result.refusal()), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            boolean creative = sp.isCreative();
            java.util.List<String> back = new java.util.ArrayList<>(result.crystalsBack());
            String third = player.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE);
            if (creative && third != null && !third.equals("none") && !third.isEmpty() && !back.contains(third)) back.add(third);   // the third's crystal comes back too, like the others (docs/37)
            release(sp);
            for (String identity : back) {
                Item crystal = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(CrystalRelease.crystalId(identity)));
                if (crystal != Items.AIR) ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(crystal));
            }
            if (!creative) stack.shrink(1);
            ServerLevel sl = sp.serverLevel();
            sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
            sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.8F);
            sp.sendSystemMessage(Component.literal(CrystalRelease.message(primary, creative)));
            ModAdvancements.award(sp, "release");
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Everything a crystal gave the player, gone: back to a plain human (as if she never used one). */
    static void release(ServerPlayer player) {
        player.setData(DateALiveMod.SPIRIT_TYPE, "none");
        player.setData(DateALiveMod.SECONDARY_SPIRIT_TYPE, "none");
        player.setData(DateALiveMod.TERTIARY_SPIRIT_TYPE, "none");                // the Catalyst's third too (docs/37); the Catalyst stays bound
        player.setData(DateALiveMod.IS_INVERSE, false);
        player.setData(DateALiveMod.IS_TRANSFORMED, false);
        player.setData(DateALiveMod.ACTIVE_SONG, "none");
        player.setData(DateALiveMod.ABILITY_SLOT_1, "none");
        player.setData(DateALiveMod.ABILITY_SLOT_2, "none");
        player.setData(DateALiveMod.RASIEL_DODGE_ACTIVE, false);
        player.setData(DateALiveMod.HANIEL_DODGE_ACTIVE, false);
        player.setData(DateALiveMod.MORPH_IDENTITY, "none");
        player.setData(DateALiveMod.HANIEL_MIMIC_TARGET, "none");
        player.setData(DateALiveMod.DEVOURING_TIME_ACTIVE, false);
        player.setData(DateALiveMod.FAVORITE_ITEM, "none");          // a new crystal asks for a favorite item again
        ReiryokuPool.lose(player);                                    // or the magicules her Spirit gave her, with Tensura (docs/41)
        player.getPersistentData().putInt("malakh_flight_ticks", 0);
        player.getAbilities().setFlyingSpeed(0.05F);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
        }
        player.onUpdateAbilities();
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SpiritFormEvents.MALAKH_SPEED_ID);
        SpiritStats.updateShidoStats(player);                         // her stat bonuses go (a human has none)
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Use it to give up your Sephira crystal"));
        tooltip.add(Component.literal("§7and become human again."));
        tooltip.add(Component.literal("§cSurvival: the crystal is lost for good."));
    }
}
