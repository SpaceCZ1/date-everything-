package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: an Uplink Dish's scan (docs/35): the dish, how far it looked, the map (Uplink.MAP by Uplink.MAP cells,
 * each Uplink.pack's byte: a map colour and its shade, 0 unknown) and what's on it (Uplink.Marker, at most Uplink.MAX_MARKS).
 * Only game data. The client keeps the last one (its window draws it).
 */
public record UplinkScanPayload(BlockPos pos, int radius, byte[] cells, List<Uplink.Marker> marks) implements CustomPacketPayload {
    public static final Type<UplinkScanPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "uplink_scan"));
    static final int CELLS = Uplink.MAP * Uplink.MAP;

    /** The last scan this client got (client side only; null: none yet). */
    public static volatile UplinkScanPayload last;

    public static final StreamCodec<FriendlyByteBuf, UplinkScanPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, UplinkScanPayload>() {
        @Override
        public UplinkScanPayload decode(FriendlyByteBuf buf) {
            BlockPos pos = buf.readBlockPos();
            int radius = buf.readVarInt();
            byte[] cells = new byte[CELLS];
            buf.readBytes(cells);
            int n = Math.min(Uplink.MAX_MARKS, buf.readVarInt());
            List<Uplink.Marker> marks = new ArrayList<>();
            for (int i = 0; i < n; i++) marks.add(new Uplink.Marker(Uplink.Mark.of(buf.readByte()), buf.readVarInt(), buf.readVarInt(), buf.readUtf(64)));
            return new UplinkScanPayload(pos, radius, cells, marks);
        }

        @Override
        public void encode(FriendlyByteBuf buf, UplinkScanPayload p) {
            buf.writeBlockPos(p.pos());
            buf.writeVarInt(p.radius());
            byte[] cells = p.cells() != null && p.cells().length == CELLS ? p.cells() : new byte[CELLS];
            buf.writeBytes(cells);
            int n = Math.min(Uplink.MAX_MARKS, p.marks().size());
            buf.writeVarInt(n);
            for (int i = 0; i < n; i++) {
                Uplink.Marker m = p.marks().get(i);
                buf.writeByte(m.mark().ordinal());
                buf.writeVarInt(m.dx());
                buf.writeVarInt(m.dz());
                String name = m.name() == null ? "" : m.name();
                buf.writeUtf(name.length() > 64 ? name.substring(0, 64) : name, 64);
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** The cell at map column {@code x}, row {@code z} (0: unknown). */
    public int cell(int x, int z) {
        if (cells == null || x < 0 || z < 0 || x >= Uplink.MAP || z >= Uplink.MAP) return 0;
        return cells[z * Uplink.MAP + x] & 0xFF;
    }

    public static void handleData(UplinkScanPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> last = payload);
    }
}
