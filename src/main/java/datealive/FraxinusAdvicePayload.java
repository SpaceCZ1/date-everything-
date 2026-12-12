package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: Fraxinus advice for the open conversation window. */
public record FraxinusAdvicePayload(int targetEntityId, String speaker, String text) implements CustomPacketPayload {
    public static final Type<FraxinusAdvicePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "fraxinus_advice"));
    public static final StreamCodec<FriendlyByteBuf, FraxinusAdvicePayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public FraxinusAdvicePayload decode(FriendlyByteBuf buf) {
            return new FraxinusAdvicePayload(buf.readInt(), buf.readUtf(32), buf.readUtf(300));
        }

        @Override
        public void encode(FriendlyByteBuf buf, FraxinusAdvicePayload p) {
            buf.writeInt(p.targetEntityId());
            buf.writeUtf(Fraxinus.clip(p.speaker(), 32), 32);
            buf.writeUtf(Fraxinus.clip(p.text(), 300), 300);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(final FraxinusAdvicePayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> ConversationClient.advice(payload));
    }
}
