package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SelectAbilityPayload(String abilityName, int slot) implements CustomPacketPayload {

    public static final Type<SelectAbilityPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "select_ability"));

    public static final StreamCodec<FriendlyByteBuf, SelectAbilityPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SelectAbilityPayload::abilityName,
            ByteBufCodecs.INT, SelectAbilityPayload::slot,
            SelectAbilityPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(SelectAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();

            // FIX: the server used to believe whatever the client sent. Now the player has to be a spirit user, the slot
            // has to exist, and the ability has to be one of HER abilities (this also covers the instant Summon casts).
            if (payload.slot() != 1 && payload.slot() != 2) return;
            if (WizardProgress.isWizard(player)) {
                // a Wizard binds her techniques to the cast keys the same way
                if (!WizardTechniques.available(player).contains(payload.abilityName())) return;
                player.setData(payload.slot() == 1 ? DateALiveMod.ABILITY_SLOT_1 : DateALiveMod.ABILITY_SLOT_2, payload.abilityName());
                player.displayClientMessage(Component.literal("§bSlot [" + (payload.slot() == 1 ? "V" : "B") + "] Bound: " + payload.abilityName()), true);
                return;
            }
            if (!SpiritAbilities.isSpiritUser(player)) return;
            if (!SpiritAbilities.getAvailableAbilities(player).contains(payload.abilityName())) return;

            // 1. INSTANT CAST OVERRIDE
            // If the ability starts with "Summon", trigger it immediately and DO NOT save it to a slot!
            if (payload.abilityName().startsWith("Summon ")) {
                AbilityExecutor.execute(player, payload.abilityName());
                return;
            }

            // 2. BIND TO SLOT
            if (payload.slot() == 1) {
                player.setData(DateALiveMod.ABILITY_SLOT_1, payload.abilityName());
                player.displayClientMessage(Component.literal("§eSlot [V] Bound: " + payload.abilityName()), true);
            } else if (payload.slot() == 2) {
                player.setData(DateALiveMod.ABILITY_SLOT_2, payload.abilityName());
                player.displayClientMessage(Component.literal("§eSlot [B] Bound: " + payload.abilityName()), true);
            }
        });
    }
}