package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

// NEW: We now send an integer (1 or 2) to tell the server which key was pressed
public record ExecuteAbilityPayload(int slot) implements CustomPacketPayload {

    public static final Type<ExecuteAbilityPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "execute_ability"));

    public static final StreamCodec<FriendlyByteBuf, ExecuteAbilityPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ExecuteAbilityPayload::slot,
            ExecuteAbilityPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(ExecuteAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();

            // FIX: the server used to run whatever was in the slot for anybody. Now: a valid slot, a spirit user, and the ability
            // must still be one of her abilities (a lost corridor can leave an old ability bound to a key).
            if (payload.slot() != 1 && payload.slot() != 2) return;
            if (WizardProgress.isWizard(player)) {
                // a Wizard's cast keys use her techniques (paid in heat): WizardTechniques checks the rest
                String technique = player.getData(payload.slot() == 1 ? DateALiveMod.ABILITY_SLOT_1 : DateALiveMod.ABILITY_SLOT_2);
                if (player instanceof net.minecraft.server.level.ServerPlayer sp && WizardTechniques.available(player).contains(technique)) {
                    WizardTechniques.cast(sp, technique);
                }
                return;
            }
            if (!SpiritAbilities.isSpiritUser(player)) return;

            // Read from the correct slot based on the key pressed
            String ability = player.getData(payload.slot() == 1 ? DateALiveMod.ABILITY_SLOT_1 : DateALiveMod.ABILITY_SLOT_2);

            if (!SpiritAbilities.getAvailableAbilities(player).contains(ability)) return;

            AbilityExecutor.execute(player, ability);
            // a non-combat Angel use only sets off the AST if the server says so ([angelUses] alertAst)
            boolean quiet = AngelUseService.handles(ability) && !DateALiveConfig.angelUseRules().general().alertAst();
            if (!quiet && player instanceof net.minecraft.server.level.ServerPlayer sp) AstRaidService.raise(sp, AstAlert.Cause.ABILITY);
        });
    }
}