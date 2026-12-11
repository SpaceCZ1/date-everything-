package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: the Wizard rules in force (the config's [wizard] numbers and the world's gamerules, Wizards.Rules.encode),
 * when a player joins and whenever they change. Her game needs them to show her level, bandwidth, heat and the weapons' heat
 * bars; the server's config itself is never sent (it holds the API keys).
 */
public record WizardRulesPayload(String rules) implements CustomPacketPayload {
    public static final Type<WizardRulesPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "wizard_rules"));

    public static final StreamCodec<FriendlyByteBuf, WizardRulesPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, WizardRulesPayload>() {
        @Override
        public WizardRulesPayload decode(FriendlyByteBuf buf) {
            return new WizardRulesPayload(buf.readUtf(2048));
        }

        @Override
        public void encode(FriendlyByteBuf buf, WizardRulesPayload p) {
            buf.writeUtf(p.rules(), 2048);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(WizardRulesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> WizardProgress.clientRules = Wizards.Rules.decode(payload.rules()));
    }
}
