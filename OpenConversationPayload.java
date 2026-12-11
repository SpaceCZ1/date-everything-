package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: open the conversation window.
 *
 * ai = true: she answers what the player types (the AI's lines arrive in ChatReplyPayload).
 * ai = false: a scripted talk; the client builds it from identity, affection, sealed, seed and avoidMask with
 * ConversationEngine, exactly as the server will check it.
 *
 * @param name        her name; power: her power ("Sandalphon"); personality: a label ("Shy")
 * @param twin,puppet extra names used by a few scripted lines
 * @param notice      a line to show at the top, e.g. why the AI is not used ("" for none)
 * @param dateBonus   this talk is a date: the extra affection it earns if she does not walk out (0 otherwise)
 * @param hints       how many times "Ask Fraxinus" may be used in this talk; hintWrong: percent of bad advice
 */
public record OpenConversationPayload(int targetEntityId, boolean ai, String name, String personality, String power,
                                      String identity, int affection, boolean sealed, String favoriteItem, long seed,
                                      long avoidMask, int maxMessages, int maxMessageLength, int lifeGood, int lifeNeutral,
                                      int lifeBad, String twin, String puppet, String notice, int dateBonus,
                                      int hints, int hintWrong) implements CustomPacketPayload {
    public static final Type<OpenConversationPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_conversation"));

    // many fields, so the codec is written out by hand (reading and writing must use the same order)
    public static final StreamCodec<FriendlyByteBuf, OpenConversationPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, OpenConversationPayload>() {
        @Override
        public OpenConversationPayload decode(FriendlyByteBuf buf) {
            return new OpenConversationPayload(buf.readInt(), buf.readBoolean(), buf.readUtf(64), buf.readUtf(64), buf.readUtf(64),
                    buf.readUtf(64), buf.readInt(), buf.readBoolean(), buf.readUtf(256), buf.readLong(),
                    buf.readLong(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(),
                    buf.readInt(), buf.readUtf(64), buf.readUtf(64), buf.readUtf(400), buf.readInt(),
                    buf.readInt(), buf.readInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenConversationPayload p) {
            buf.writeInt(p.targetEntityId());
            buf.writeBoolean(p.ai());
            buf.writeUtf(p.name(), 64);
            buf.writeUtf(p.personality(), 64);
            buf.writeUtf(p.power(), 64);
            buf.writeUtf(p.identity(), 64);
            buf.writeInt(p.affection());
            buf.writeBoolean(p.sealed());
            buf.writeUtf(p.favoriteItem(), 256);
            buf.writeLong(p.seed());
            buf.writeLong(p.avoidMask());
            buf.writeInt(p.maxMessages());
            buf.writeInt(p.maxMessageLength());
            buf.writeInt(p.lifeGood());
            buf.writeInt(p.lifeNeutral());
            buf.writeInt(p.lifeBad());
            buf.writeUtf(p.twin(), 64);
            buf.writeUtf(p.puppet(), 64);
            buf.writeUtf(p.notice(), 400);
            buf.writeInt(p.dateBonus());
            buf.writeInt(p.hints());
            buf.writeInt(p.hintWrong());
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(OpenConversationPayload payload, IPayloadContext context) {
        // only a static call, so a dedicated server never has to load the client's screen classes
        context.enqueueWork(() -> ConversationClient.open(payload));
    }
}
