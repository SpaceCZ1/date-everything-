package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: open the settings screen (docs/40). {@code canEdit}: she may change settings (an operator, or the
 * single-player host); {@code status}: what the server says about other mods and power (Compat.status). The settings
 * themselves aren't in it: her game already has the server's (they're synced when she joins). Only game data.
 */
public record OpenSettingsPayload(boolean canEdit, List<String> status) implements CustomPacketPayload {
    public static final Type<OpenSettingsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "open_settings"));
    /** At most this many status lines, each at most LINE characters. */
    static final int MAX = 64, LINE = 256;

    public static final StreamCodec<FriendlyByteBuf, OpenSettingsPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, OpenSettingsPayload>() {
        @Override
        public OpenSettingsPayload decode(FriendlyByteBuf buf) {
            boolean canEdit = buf.readBoolean();
            int n = Math.min(MAX, Math.max(0, buf.readVarInt()));
            List<String> status = new ArrayList<>(n);
            for (int i = 0; i < n; i++) status.add(buf.readUtf(LINE));
            return new OpenSettingsPayload(canEdit, List.copyOf(status));
        }

        @Override
        public void encode(FriendlyByteBuf buf, OpenSettingsPayload p) {
            buf.writeBoolean(p.canEdit());
            List<String> status = p.status().size() > MAX ? p.status().subList(0, MAX) : p.status();
            buf.writeVarInt(status.size());
            for (String s : status) buf.writeUtf(s.length() > LINE ? s.substring(0, LINE) : s, LINE);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(OpenSettingsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SettingsClient.open(payload));
    }
}
