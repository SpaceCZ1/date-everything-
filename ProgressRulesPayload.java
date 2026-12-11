package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: the progression rules in force (the config's numbers and the world's gamerules, Progression.Rules.encode),
 * when a player joins and whenever they change. The player's game needs them to show which skills she knows, her Reiryoku and
 * the skill tree; the server's config itself is never sent (it holds the API keys).
 */
public record ProgressRulesPayload(String rules) implements CustomPacketPayload {
    public static final Type<ProgressRulesPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "progress_rules"));

    public static final StreamCodec<FriendlyByteBuf, ProgressRulesPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, ProgressRulesPayload>() {
        @Override
        public ProgressRulesPayload decode(FriendlyByteBuf buf) {
            return new ProgressRulesPayload(buf.readUtf(1024));
        }

        @Override
        public void encode(FriendlyByteBuf buf, ProgressRulesPayload p) {
            buf.writeUtf(p.rules(), 1024);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(ProgressRulesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SpiritProgress.clientRules = Progression.Rules.decode(payload.rules()));
    }
}
