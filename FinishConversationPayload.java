package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: the conversation window closed.
 * Scripted talks: choices are the kinds of answer the player picked (0 good, 1 neutral, 2 bad), in order; the server
 * replays them to work out the result. AI talks: choices is empty and it just means "I'm leaving".
 */
public record FinishConversationPayload(int targetEntityId, byte[] choices) implements CustomPacketPayload {
    public static final Type<FinishConversationPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "finish_conversation"));

    public static final StreamCodec<FriendlyByteBuf, FinishConversationPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, FinishConversationPayload>() {
        @Override
        public FinishConversationPayload decode(FriendlyByteBuf buf) {
            return new FinishConversationPayload(buf.readInt(), buf.readByteArray(16));
        }

        @Override
        public void encode(FriendlyByteBuf buf, FinishConversationPayload p) {
            buf.writeInt(p.targetEntityId());
            buf.writeByteArray(p.choices());
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public int[] choiceList() {
        int[] out = new int[choices.length];
        for (int i = 0; i < choices.length; i++) out[i] = choices[i];
        return out;
    }

    public static void handleData(FinishConversationPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> TalkService.finish((ServerPlayer) context.player(), payload.targetEntityId(), payload.choiceList()));
    }
}
