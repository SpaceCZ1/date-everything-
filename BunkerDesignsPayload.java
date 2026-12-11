package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Server -> client: the server's bunker designs (their ids and JSON), for the picker and the preview. */
public record BunkerDesignsPayload(List<String> ids, List<String> json) implements CustomPacketPayload {
    public static final Type<BunkerDesignsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "bunker_designs"));
    static final int MAX = 256, MAX_JSON = 262_144;

    public static BunkerDesignsPayload of(Map<String, String> designs) {
        List<String> ids = new ArrayList<>(), json = new ArrayList<>();
        for (Map.Entry<String, String> e : designs.entrySet()) {
            if (ids.size() >= MAX || e.getValue().length() > MAX_JSON) continue;
            ids.add(e.getKey());
            json.add(e.getValue());
        }
        return new BunkerDesignsPayload(ids, json);
    }

    public Map<String, String> designs() {
        Map<String, String> out = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(ids.size(), json.size()); i++) out.put(ids.get(i), json.get(i));
        return out;
    }

    public static final StreamCodec<FriendlyByteBuf, BunkerDesignsPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, BunkerDesignsPayload>() {
        @Override
        public BunkerDesignsPayload decode(FriendlyByteBuf buf) {
            int n = Math.min(MAX, buf.readVarInt());
            List<String> ids = new ArrayList<>(), json = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                ids.add(buf.readUtf(256));
                json.add(buf.readUtf(MAX_JSON));
            }
            return new BunkerDesignsPayload(ids, json);
        }

        @Override
        public void encode(FriendlyByteBuf buf, BunkerDesignsPayload p) {
            int n = Math.min(MAX, Math.min(p.ids().size(), p.json().size()));
            buf.writeVarInt(n);
            for (int i = 0; i < n; i++) {
                buf.writeUtf(p.ids().get(i), 256);
                buf.writeUtf(p.json().get(i), MAX_JSON);
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(BunkerDesignsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> BunkerDesigns.load(payload.designs(), true));
    }
}
