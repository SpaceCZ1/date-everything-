package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: open the Ratatoskr Manual (docs/39). {@code earned}: the mod's advancements she has (they unlock the
 * late-game entries); {@code locked}: whether entries are locked until found (the server's setting); {@code atBlock}: she sneaked,
 * so open the page about the block she's looking at. Only game data.
 */
public record OpenManualPayload(List<String> earned, boolean locked, boolean atBlock) implements CustomPacketPayload {
    public static final Type<OpenManualPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_manual"));
    /** No more advancement ids than this in one payload. */
    static final int MAX = 512;

    public static final StreamCodec<FriendlyByteBuf, OpenManualPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, OpenManualPayload>() {
        @Override
        public OpenManualPayload decode(FriendlyByteBuf buf) {
            int n = Math.min(MAX, Math.max(0, buf.readVarInt()));
            List<String> earned = new ArrayList<>(n);
            for (int i = 0; i < n; i++) earned.add(buf.readUtf(256));
            return new OpenManualPayload(List.copyOf(earned), buf.readBoolean(), buf.readBoolean());
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenManualPayload p) {
            List<String> earned = p.earned().size() > MAX ? p.earned().subList(0, MAX) : p.earned();
            buf.writeVarInt(earned.size());
            for (String s : earned) buf.writeUtf(s, 256);
            buf.writeBoolean(p.locked());
            buf.writeBoolean(p.atBlock());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(OpenManualPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ManualClient.open(payload));
    }
}
