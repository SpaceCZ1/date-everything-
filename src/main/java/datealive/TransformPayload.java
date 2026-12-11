package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TransformPayload() implements CustomPacketPayload {

    public static final Type<TransformPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "transform"));
    public static final StreamCodec<FriendlyByteBuf, TransformPayload> STREAM_CODEC = StreamCodec.unit(new TransformPayload());

    // Attribute Modifiers IDs
    private static final ResourceLocation STR_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_strength");
    private static final ResourceLocation AGI_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_agility");
    private static final ResourceLocation CON_HP_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_consistency_hp");
    private static final ResourceLocation CON_ARMOR_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_consistency_armor");

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(TransformPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();

            String sealedSpirits = player.getData(DateALiveMod.SEALED_SPIRITS);
            if (!sealedSpirits.isEmpty()) {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("§dYou draw power passively through your Corridors. No transformation required."), true);
                return;
            }

            String spiritType = player.getData(DateALiveMod.SPIRIT_TYPE);
            if (spiritType.equals("none")) return;

            boolean currentlyTransformed = player.getData(DateALiveMod.IS_TRANSFORMED);

            if (!currentlyTransformed) {
                // --- TRANSFORMING INTO A SPIRIT ---
                player.setData(DateALiveMod.IS_TRANSFORMED, true);
                if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    AstRaidService.raise(sp, AstAlert.Cause.TRANSFORM);
                    ModAdvancements.award(sp, "transform");
                }

                applyFormModifiers(player);

                player.heal(player.getMaxHealth());

                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                        ItemStack currentArmor = player.getItemBySlot(slot);
                        if (!currentArmor.isEmpty()) {
                            if (!player.getInventory().add(currentArmor)) {
                                player.drop(currentArmor, false);
                            }
                            player.setItemSlot(slot, ItemStack.EMPTY);
                        }
                    }
                }

                // Her astral dress, in the design picked for her (the first, like her own, until one is picked).
                // FIX: one list for every spirit now (AstralDressItem.pieces); Beelzebub and Lucifugus were missing, so they got none.
                Item[] dress = AstralDressItem.pieces(spiritType);
                if (dress != null) {
                    int style = AstralDresses.worn(player.getData(DateALiveMod.DRESS_STYLES), spiritType);
                    player.setItemSlot(EquipmentSlot.HEAD, AstralDressItem.styled(dress[0], style));
                    player.setItemSlot(EquipmentSlot.CHEST, AstralDressItem.styled(dress[1], style));
                    player.setItemSlot(EquipmentSlot.LEGS, AstralDressItem.styled(dress[2], style));
                    player.setItemSlot(EquipmentSlot.FEET, AstralDressItem.styled(dress[3], style));
                }

                // The first time as a spirit whose dresses have designs: the picker opens (the key reopens it any time after).
                if (AstralDresses.designed(spiritType) && AstralDresses.chosen(player.getData(DateALiveMod.DRESS_STYLES), spiritType) < 0) {
                    player.setData(DateALiveMod.DRESS_STYLES, AstralDresses.choose(player.getData(DateALiveMod.DRESS_STYLES), spiritType, 0));
                    if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, new OpenDressPickerPayload(spiritType));
                    }
                }

                player.level().playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.0F, 1.5F);

            } else if (QliphaService.inverted(player)) {
                // inverted (docs/42): the Qlipha holds on until she's brought back or burns out
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("§5The Qlipha won't let go: you can't detransform while inverted."), true);
            } else {
                // --- DETRANSFORMING BACK TO HUMAN ---
                player.setData(DateALiveMod.IS_TRANSFORMED, false);
                player.setData(DateALiveMod.ACTIVE_SONG, "none");
                player.setData(DateALiveMod.RASIEL_DODGE_ACTIVE, false);
                player.setData(DateALiveMod.HANIEL_DODGE_ACTIVE, false);
                player.setData(DateALiveMod.MORPH_IDENTITY, "none");

                player.getPersistentData().putInt("malakh_flight_ticks", 0);
                player.getAbilities().setFlyingSpeed(0.05F);
                if (!player.isCreative() && !player.isSpectator()) {
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                }
                player.onUpdateAbilities();

                AttributeInstance attackAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
                if (attackAttr != null) attackAttr.removeModifier(STR_ID);

                AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speedAttr != null) {
                    speedAttr.removeModifier(AGI_ID);
                    speedAttr.removeModifier(SpiritFormEvents.MALAKH_SPEED_ID);
                }

                AttributeInstance hpAttr = player.getAttribute(Attributes.MAX_HEALTH);
                if (hpAttr != null) {
                    hpAttr.removeModifier(CON_HP_ID);
                    if (player.getHealth() > player.getMaxHealth()) {
                        player.setHealth(player.getMaxHealth());
                    }
                }

                AttributeInstance armorAttr = player.getAttribute(Attributes.ARMOR);
                if (armorAttr != null) armorAttr.removeModifier(CON_ARMOR_ID);

                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                        player.setItemSlot(slot, ItemStack.EMPTY);
                    }
                }

                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    if (player.getInventory().getItem(i).getItem() instanceof SpiritWeaponItem) {
                        player.getInventory().setItem(i, ItemStack.EMPTY);
                    }
                }

                player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        });
    }

    // FIX: moved out of handleData so it can be applied again after the player dies (vanilla resets attribute modifiers on death)
    public static void applyFormModifiers(Player player) {
        SpiritStats.Profile stats = SpiritStats.getForPlayer(player);

        AttributeInstance attackAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr != null) {
            attackAttr.removeModifier(STR_ID);
            attackAttr.addPermanentModifier(new AttributeModifier(STR_ID, stats.bonusDamage() * 0.25, AttributeModifier.Operation.ADD_VALUE));
        }

        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.removeModifier(AGI_ID);
            speedAttr.addPermanentModifier(new AttributeModifier(AGI_ID, stats.bonusSpeed() * 0.001, AttributeModifier.Operation.ADD_VALUE));
        }

        AttributeInstance hpAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) {
            hpAttr.removeModifier(CON_HP_ID);
            hpAttr.addPermanentModifier(new AttributeModifier(CON_HP_ID, stats.bonusHealth() * 0.5, AttributeModifier.Operation.ADD_VALUE));
        }

        AttributeInstance armorAttr = player.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            armorAttr.removeModifier(CON_ARMOR_ID);
        }
    }
}