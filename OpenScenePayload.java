package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: a scene of her story (docs/45). Her lines (each with who says it: "" for narration), your answers, and the
 * lines that follow each answer (replyOf: which answer each belongs to). token: which chapter and step it is, sent back with
 * the answer (0: the story's last words, nothing to answer). Only game data, every list and string limited.
 */
public record OpenScenePayload(int entityId, int token, String title, List<String> speakers, List<String> texts, List<String> options,
                               List<Integer> replyOf, List<String> replySpeakers, List<String> replyTexts) implements CustomPacketPayload {
    public static final Type<OpenScenePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_scene"));
    static final int MAX_LINES = 24, MAX_OPTIONS = 4, MAX_TEXT = 400, MAX_NAME = 64;

    static List<String> readStrings(FriendlyByteBuf buf, int max, int len) {
        int n = Math.min(buf.readVarInt(), max);
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(buf.readUtf(len));
        return out;
    }

    static void writeStrings(FriendlyByteBuf buf, List<String> list, int max, int len) {
        int n = Math.min(list.size(), max);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            String s = list.get(i) == null ? "" : list.get(i);
            buf.writeUtf(s.length() > len ? s.substring(0, len) : s, len);
        }
    }

    public static final StreamCodec<FriendlyByteBuf, OpenScenePayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, OpenScenePayload>() {
        @Override
        public OpenScenePayload decode(FriendlyByteBuf buf) {
            int id = buf.readInt(), token = buf.readVarInt();
            String title = buf.readUtf(MAX_NAME * 2);
            List<String> speakers = readStrings(buf, MAX_LINES, MAX_NAME), texts = readStrings(buf, MAX_LINES, MAX_TEXT), options = readStrings(buf, MAX_OPTIONS, MAX_TEXT);
            int n = Math.min(buf.readVarInt(), MAX_LINES);
            List<Integer> of = new ArrayList<>(n);
            for (int i = 0; i < n; i++) of.add(buf.readVarInt());
            return new OpenScenePayload(id, token, title, speakers, texts, options, of, readStrings(buf, MAX_LINES, MAX_NAME), readStrings(buf, MAX_LINES, MAX_TEXT));
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenScenePayload p) {
            buf.writeInt(p.entityId());
            buf.writeVarInt(p.token());
            buf.writeUtf(p.title().length() > MAX_NAME * 2 ? p.title().substring(0, MAX_NAME * 2) : p.title(), MAX_NAME * 2);
            writeStrings(buf, p.speakers(), MAX_LINES, MAX_NAME);
            writeStrings(buf, p.texts(), MAX_LINES, MAX_TEXT);
            writeStrings(buf, p.options(), MAX_OPTIONS, MAX_TEXT);
            int n = Math.min(p.replyOf().size(), MAX_LINES);
            buf.writeVarInt(n);
            for (int i = 0; i < n; i++) buf.writeVarInt(p.replyOf().get(i));
            writeStrings(buf, p.replySpeakers(), MAX_LINES, MAX_NAME);
            writeStrings(buf, p.replyTexts(), MAX_LINES, MAX_TEXT);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(OpenScenePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SceneScreen.show(payload));
    }
}
