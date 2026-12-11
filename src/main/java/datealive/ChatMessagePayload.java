package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: what the player typed to her in an AI conversation. The server cleans and shortens it. */
public record ChatMessagePayload(int targetEntityId, String text) implements CustomPacketPayload {
    public static final Type<ChatMessagePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "chat_message"));

    /** Longer messages are refused while reading (the config's own limit is lower and applied by the server). */
    public static final int MAX_WIRE_LENGTH = 600;

    public static final StreamCodec<FriendlyByteBuf, ChatMessagePayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, ChatMessagePayload>() {
        @Override
        public ChatMessagePayload decode(FriendlyByteBuf buf) {
            return new ChatMessagePayload(buf.readInt(), buf.readUtf(MAX_WIRE_LENGTH));
        }

        @Override
        public void encode(FriendlyByteBuf buf, ChatMessagePayload p) {
            buf.writeInt(p.targetEntityId());
            buf.writeUtf(p.text(), MAX_WIRE_LENGTH);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(ChatMessagePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> TalkService.message((ServerPlayer) context.player(), payload.targetEntityId(), payload.text()));
    }
}
