package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: show a speech bubble over a spirit for a few seconds. ticks = how long. */
public record SpeechBubblePayload(int entityId, String text, int ticks) implements CustomPacketPayload {
    public static final Type<SpeechBubblePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "speech_bubble"));

    public static final StreamCodec<FriendlyByteBuf, SpeechBubblePayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, SpeechBubblePayload>() {
        @Override
        public SpeechBubblePayload decode(FriendlyByteBuf buf) {
            return new SpeechBubblePayload(buf.readInt(), buf.readUtf(500), buf.readInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, SpeechBubblePayload p) {
            buf.writeInt(p.entityId());
            buf.writeUtf(p.text(), 500);
            buf.writeInt(p.ticks());
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(SpeechBubblePayload payload, IPayloadContext context) {
        // a static call with plain values, so a dedicated server never loads the client-side drawing code
        context.enqueueWork(() -> SpeechBubbleClient.show(payload.entityId(), payload.text(), payload.ticks()));
    }
}
