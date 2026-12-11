package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client, AI conversations only: what she said, and how the talk stands.
 *
 * kind OPENING: her first line.  REPLY: her answer to the player's message (role/points/terrible describe how she
 * took it).  END: the talk is over (endReason says why; delta and newAffection are the final result; text is an
 * optional line from the game, such as an error).
 */
public record ChatReplyPayload(int targetEntityId, int kind, String text, int role, int points, boolean terrible,
                               int messagesLeft, int patienceLeft, int good, int neutral, int bad,
                               int endReason, int delta, int newAffection) implements CustomPacketPayload {
    public static final Type<ChatReplyPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "chat_reply"));

    public static final int OPENING = 0, REPLY = 1, END = 2;
    public static final int END_NONE = 0, END_COMPLETED = 1, END_WALKOUT = 2, END_LEFT = 3, END_ERROR = 4, END_GONE = 5;

    public static final StreamCodec<FriendlyByteBuf, ChatReplyPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, ChatReplyPayload>() {
        @Override
        public ChatReplyPayload decode(FriendlyByteBuf buf) {
            return new ChatReplyPayload(buf.readInt(), buf.readInt(), buf.readUtf(1000), buf.readInt(), buf.readInt(), buf.readBoolean(),
                    buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(),
                    buf.readInt(), buf.readInt(), buf.readInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, ChatReplyPayload p) {
            buf.writeInt(p.targetEntityId());
            buf.writeInt(p.kind());
            buf.writeUtf(p.text(), 1000);
            buf.writeInt(p.role());
            buf.writeInt(p.points());
            buf.writeBoolean(p.terrible());
            buf.writeInt(p.messagesLeft());
            buf.writeInt(p.patienceLeft());
            buf.writeInt(p.good());
            buf.writeInt(p.neutral());
            buf.writeInt(p.bad());
            buf.writeInt(p.endReason());
            buf.writeInt(p.delta());
            buf.writeInt(p.newAffection());
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(ChatReplyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ConversationClient.reply(payload));
    }
}
