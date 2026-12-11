package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;

public class SephiraCrystalItem extends Item {

    private final String spiritIdentity;
    private final boolean isInverse;

    public SephiraCrystalItem(Properties properties, String spiritIdentity, boolean isInverse) {
        super(properties);
        this.spiritIdentity = spiritIdentity;
        this.isInverse = isInverse;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        String currentSpirit = player.getData(DateALiveMod.SPIRIT_TYPE);
        String sealedSpirits = player.getData(DateALiveMod.SEALED_SPIRITS);

        // 0. MUTUAL EXCLUSION: a licensed Wizard's Realizer and a crystal can't share one body (creative too)
        if (WizardProgress.isWizard(player)) {
            if (!level.isClientSide()) player.sendSystemMessage(Component.literal("§c" + WizardProgress.WIZARD_REFUSAL));
            return InteractionResultHolder.fail(itemStack);
        }

        // 1. MUTUAL EXCLUSION: Shido check
        if (!sealedSpirits.isEmpty() && !player.isCreative()) {
            if (!level.isClientSide()) {
                player.sendSystemMessage(Component.literal("§cYou walk the path of the Sealer. Your human body cannot directly absorb a Sephira Crystal!"));
            }
            return InteractionResultHolder.fail(itemStack);
        }

        // 2. Already a True Spirit check
        if (!currentSpirit.equals("none") && !player.isCreative()) {
            if (!level.isClientSide()) {
                boolean currentlyInverse = player.getData(DateALiveMod.IS_INVERSE);
                String message = currentlyInverse ? "You are already bound to a Demon King!" : "You are already bound to an Angel!";
                player.sendSystemMessage(Component.literal("§c" + message));
            }
            return InteractionResultHolder.fail(itemStack);
        }

        // 3. Transformation safety check
        if (player.getData(DateALiveMod.IS_TRANSFORMED)) {
            if (!level.isClientSide()) {
                player.sendSystemMessage(Component.literal("§cYou must detransform (quick wheel: Detransform) before switching spirits!"));
            }
            return InteractionResultHolder.fail(itemStack);
        }

        // === 4. NEW: SERVER CAPACITY CHECK ===
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            // Only enforce the rule for non-creative players
            if (!player.isCreative()) {
                int maxSpiritsAllowed = serverLevel.getGameRules().getInt(DateALiveMod.MAX_SPIRITS_RULE);
                int currentSpiritCount = 0;

                // Scan every player online
                for (ServerPlayer serverPlayer : serverLevel.getServer().getPlayerList().getPlayers()) {
                    if (!serverPlayer.getData(DateALiveMod.SPIRIT_TYPE).equals("none")) {
                        currentSpiritCount++;
                    }
                }

                // If the limit is reached, reject the crystal!
                if (currentSpiritCount >= maxSpiritsAllowed) {
                    player.sendSystemMessage(Component.literal("§cThe world's Reiryoku capacity is full (" + currentSpiritCount + "/" + maxSpiritsAllowed + "). The crystal rejects you."));
                    level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.5F);
                    return InteractionResultHolder.fail(itemStack);
                }
            }
        }

        // 5. Proceed with the transformation / override
        if (!level.isClientSide()) {
            if (player.isCreative()) {
                player.setData(DateALiveMod.SEALED_SPIRITS, "");
            }

            player.setData(DateALiveMod.SPIRIT_TYPE, this.spiritIdentity);
            player.setData(DateALiveMod.IS_INVERSE, this.isInverse);
            player.setData(DateALiveMod.ACTIVE_SONG, "none");
            player.setData(DateALiveMod.ABILITY_SLOT_1, "none");
            player.setData(DateALiveMod.ABILITY_SLOT_2, "none");
            player.setData(DateALiveMod.IS_TRANSFORMED, false);
            player.setData(DateALiveMod.RASIEL_DODGE_ACTIVE, false);
            ReiryokuPool.fill(player);                                             // or her magicules, with Tensura (docs/41)
            level.playSound(null, player.blockPosition(),
                    this.isInverse ? SoundEvents.WITHER_SPAWN : SoundEvents.END_PORTAL_SPAWN,
                    SoundSource.PLAYERS, 1.0F, 1.0F);

            player.sendSystemMessage(Component.literal("§aSuccessfully bound to: " + this.spiritIdentity.toUpperCase()));
            if (player instanceof ServerPlayer sp) ModAdvancements.award(sp, "true_spirit");
            player.getPersistentData().putInt("malakh_flight_ticks", 0);
            player.getAbilities().setFlyingSpeed(0.05F); // Reset to default vanilla speed
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.setData(DateALiveMod.HANIEL_DODGE_ACTIVE, false);
                player.setData(DateALiveMod.MORPH_IDENTITY, "none");
            }
            player.onUpdateAbilities();

            net.minecraft.world.entity.ai.attributes.AttributeInstance speedAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speedAttr != null) speedAttr.removeModifier(SpiritFormEvents.MALAKH_SPEED_ID);

            if (!player.isCreative()) {
                itemStack.shrink(1);
            }
        }

        return InteractionResultHolder.sidedSuccess(itemStack, level.isClientSide());
    }
    public String getSpiritIdentity() {
        return this.spiritIdentity;
    }

    public boolean isInverse() {
        return this.isInverse;
    }
}
